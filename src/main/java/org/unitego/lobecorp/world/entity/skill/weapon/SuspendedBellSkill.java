package org.unitego.lobecorp.world.entity.skill.weapon;

import com.geckolib.animatable.GeoItem;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.network.tc.EntitySkillSyncPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.entity.skill.IConfigurableSkill;
import org.unitego.lobecorp.world.entity.skill.SkillParameters;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;

public class SuspendedBellSkill extends EntitySkill<Player> implements IConfigurableSkill<SuspendedBellParameters> {
	public static final Identifier RELEASE = Lobecorp.id("bell/release");
	public static final Identifier FOLD = Lobecorp.id("bell/fold");
	private static final TypedDataKey<SuspendedBellMotion> MOTION = TypedDataKey.create();
	private static final TypedDataKey<Boolean> CONTACTED = TypedDataKey.create();
	private static final TypedDataKey<Long> GEO_INSTANCE = TypedDataKey.create();
	private static final TypedDataKey<LcAnimationInstance> PLAYER_ANIMATION = TypedDataKey.create();

	public SuspendedBellSkill(Properties properties) {
		super(properties);
	}

	public static SuspendedBellMotion motion(EntitySkillRuntime<?> runtime) {
		var current = runtime.getData(MOTION);
		return current == null ? parameters(runtime).motion() : current;
	}

	public static SuspendedBellParameters parameters(EntitySkillRuntime<?> runtime) {
		if (!(runtime.skill() instanceof ConfiguredSkill<?> configured)) {
			throw new IllegalStateException("Suspended bell skill requires configured parameters");
		}
		return configured.configuration(SuspendedBellParameters.class).orElseThrow();
	}

	@Override
	public Class<SuspendedBellParameters> configurationType() {
		return SuspendedBellParameters.class;
	}

	@Override
	public Codec<SuspendedBellParameters> configurationCodec() {
		return SuspendedBellParameters.CODEC;
	}

	@Override
	public SuspendedBellParameters defaultConfiguration(SkillParameters timing) {
		return new SuspendedBellParameters(timing, SuspendedBellMotion.NONE, 0);
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		if (runtime.weaponSource() == null || !runtime.weaponSource().valid(player)) {
			return false;
		}
		if (motion(runtime) == SuspendedBellMotion.BRACE) {
			var head = SuspendedBellHead.find(player, runtime.weaponSource().hand());
			return head != null && head.anchored();
		}
		return true;
	}

	@Override
	public double timeScale(Player player, EntitySkillRuntime<Player> runtime) {
		return WeaponTimeScaleUtil.attackSpeed(player, runtime);
	}

	@Override
	public boolean isInterruptibleBySkill(Player player, EntitySkillRuntime<Player> runtime) {
		return runtime.state() == EntitySkillRuntime.SkillState.RECOVERY
				|| runtime.state() == EntitySkillRuntime.SkillState.WINDUP && motion(runtime) == SuspendedBellMotion.A2
				|| runtime.state() == EntitySkillRuntime.SkillState.ACTIVE && runtime.activeTicks() >= 4;
	}

	@Override
	public void onWindupStart(Player player, EntitySkillRuntime<Player> runtime) {
		runtime.setData(MOTION, motion(runtime));
		animate(player, runtime);
	}

	@Override
	public void onActivate(Player player, EntitySkillRuntime<Player> runtime) {
		var motion = motion(runtime);
		if (motion == SuspendedBellMotion.THROW || motion == SuspendedBellMotion.GROUND_CAST) {
			runtime.emit(new SkillFact("throw", null, player.getEyePosition()));
		} else if (motion == SuspendedBellMotion.RECALL) {
			runtime.emit(new SkillFact("recall", null, player.position()));
		} else if (motion == SuspendedBellMotion.DIVE) {
			runtime.emit(new SkillFact("fall", null, player.position()));
		}
	}

	@Override
	public boolean onControl(Player player, EntitySkillRuntime<Player> runtime, Identifier action) {
		if (action.equals(RELEASE) && motion(runtime) == SuspendedBellMotion.DIVE && !player.onGround()) {
			runtime.emit(new SkillFact("throw_down", null, player.getEyePosition()));
			runtime.emit(new SkillFact("abort_fall", null, player.position()));
			runtime.setData(MOTION, SuspendedBellMotion.THROW);
			runtime.setTicksLeft(EntitySkillUtil.scaledTicks(runtime, 6));
			animate(player, runtime);
			return true;
		}
		if (action.equals(FOLD) && motion(runtime) == SuspendedBellMotion.A2
				&& runtime.state() == EntitySkillRuntime.SkillState.ACTIVE && runtime.activeTicks() < 3
				&& runtime.getData(CONTACTED) == null) {
			runtime.setData(MOTION, SuspendedBellMotion.FOLD);
			animate(player, runtime);
			return true;
		}
		if (action.equals(RELEASE) && (motion(runtime) == SuspendedBellMotion.CHARGE || motion(runtime) == SuspendedBellMotion.BRACE)) {
			var input = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
			var head = SuspendedBellHead.find(player, runtime.weaponSource().hand());
			if (motion(runtime) == SuspendedBellMotion.BRACE && (head == null || !head.anchored())) {
				EntitySkillUtil.endRuntime(runtime);
				return true;
			}
			var next = motion(runtime) == SuspendedBellMotion.CHARGE ? input.shift ? SuspendedBellMotion.SPIN : SuspendedBellMotion.A1
					: !player.onGround() && input.shift && input.pitch > 45 && head != null && head.position().y < player.getY()
					? SuspendedBellMotion.DIVE : SuspendedBellMotion.REEL;
			runtime.setData(MOTION, next);
			runtime.setState(EntitySkillRuntime.SkillState.ACTIVE);
			runtime.setTicksLeft(EntitySkillUtil.scaledTicks(runtime, next == SuspendedBellMotion.DIVE ? 30 : 8));
			if (next == SuspendedBellMotion.DIVE || next == SuspendedBellMotion.REEL) {
				runtime.emit(new SkillFact("pull", null, player.position()));
			} else {
				contact(player, runtime);
			}
			animate(player, runtime);
			return true;
		}
		return super.onControl(player, runtime, action);
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
		var motion = motion(runtime);
		if (runtime.activeTicks() == 3 && motion != SuspendedBellMotion.CHARGE && motion != SuspendedBellMotion.BRACE
				&& motion != SuspendedBellMotion.DIVE && motion != SuspendedBellMotion.REEL && motion != SuspendedBellMotion.THROW
				&& motion != SuspendedBellMotion.GROUND_CAST && motion != SuspendedBellMotion.RECALL) {
			contact(player, runtime);
		}
		if (motion == SuspendedBellMotion.BRACE && !player.level().isClientSide()
				&& SuspendedBellHead.find(player, runtime.weaponSource().hand()) == null) {
			EntitySkillUtil.endRuntime(runtime);
			return;
		}
		if (motion == SuspendedBellMotion.BRACE && !player.onGround()) {
			runtime.emit(new SkillFact("swing", null, player.position()));
		}
		if (motion(runtime) == SuspendedBellMotion.DIVE && player.onGround()) {
			runtime.setData(MOTION, SuspendedBellMotion.LAND);
			runtime.emit(new SkillFact("land", null, player.position()));
			runtime.setTicksLeft(1);
			animate(player, runtime);
		}
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		var animation = runtime.getData(PLAYER_ANIMATION);
		if (animation != null) {
			animation.retireVisual();
		}
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
		stopAnimation(player, runtime);
	}

	@Override
	public void onCancel(Player player, EntitySkillRuntime<Player> runtime) {
		if (motion(runtime) == SuspendedBellMotion.DIVE) {
			runtime.emit(new SkillFact("abort_fall", null, player.position()));
		}
		stopAnimation(player, runtime);
	}

	@Override
	public CompoundTag snapshot(EntitySkillRuntime<?> runtime) {
		var tag = new CompoundTag();
		tag.putString("motion", motion(runtime).getSerializedName());
		tag.putBoolean("contacted", Boolean.TRUE.equals(runtime.getData(CONTACTED)));
		return tag;
	}

	@Override
	@SuppressWarnings("unchecked")
	public void restore(EntitySkillRuntime<?> runtime, CompoundTag state) {
		var next = SuspendedBellMotion.fromName(state.getStringOr("motion", motion(runtime).getSerializedName()));
		boolean changed = next != motion(runtime);
		runtime.setData(MOTION, next);
		if (state.getBooleanOr("contacted", false)) {
			runtime.setData(CONTACTED, true);
		}
		boolean baseline = !runtime.receivedCallback(EntitySkillSyncPayload.Callback.WINDUP_START);
		if ((changed || baseline) && runtime.owner() instanceof Player player) {
			animate(player, (EntitySkillRuntime<Player>) runtime);
			if (baseline && player.level().isClientSide() && runtime.getData(GEO_INSTANCE) != null
					&& runtime.weaponSource().weapon() instanceof EgoWeaponItem item) {
				var manager = item.getAnimatableInstanceCache().getManagerForId(runtime.getData(GEO_INSTANCE));
				var controller = manager.getAnimationControllers().get("weapon");
				if (controller != null) {
					controller.setAnimationTime(runtime.elapsedTicks() / 20.0);
				}
				runtime.observeCallback(EntitySkillSyncPayload.Callback.WINDUP_START);
			}
		}
	}

	private static void animate(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level() instanceof ServerLevel) {
			stopPlayerAnimation(runtime);
			var definition = motion(runtime).animation();
			var source = runtime.weaponSource();
			if (definition == null) {
				return;
			}
			var animation = source == null ? LcServerAnimations.play(player, definition)
					: LcServerAnimations.playHeld(player, definition, source.hand(), source.stack());
			if (animation != null && !animation.isStopped()) {
				animation.setSpeed(WeaponTimeScaleUtil.attackSpeed(player, runtime));
				runtime.setData(PLAYER_ANIMATION, animation);
			}
			return;
		}
		var source = runtime.weaponSource();
		if (player.level().isClientSide() && source != null && source.weapon() instanceof EgoWeaponItem item) {
			long instance = GeoItem.getId(player.getItemInHand(source.hand()));
			runtime.setData(GEO_INSTANCE, instance);
			item.triggerAnim(player, instance, "weapon", motion(runtime).getSerializedName());
		}
	}

	private static void stopAnimation(Player player, EntitySkillRuntime<Player> runtime) {
		stopPlayerAnimation(runtime);
		var instance = runtime.removeData(GEO_INSTANCE);
		var source = runtime.weaponSource();
		if (player.level().isClientSide() && instance != null && source != null
				&& source.weapon() instanceof EgoWeaponItem item) {
			item.stopTriggeredAnim(player, instance, "weapon", null);
		}
	}

	private static void stopPlayerAnimation(EntitySkillRuntime<Player> runtime) {
		var animation = runtime.removeData(PLAYER_ANIMATION);
		if (animation != null) {
			animation.stop();
		}
	}

	private static void contact(Player player, EntitySkillRuntime<Player> runtime) {
		if (!(player.level() instanceof ServerLevel level) || runtime.weaponSource() == null) {
			return;
		}
		var source = runtime.weaponSource();
		double range = parameters(runtime).range();
		var center = motion(runtime) == SuspendedBellMotion.SPIN ? player.position().add(0, player.getBbHeight() * .5, 0)
				: player.getEyePosition().add(player.getLookAngle().scale(range * .5));
		var template = new HitboxTemplate(new BoxSize(range, range, range),
				target -> target instanceof LivingEntity living && EgoWeaponUtil.accepts(player, living, source.weapon()),
				hit -> {
					runtime.setData(CONTACTED, true);
					runtime.markSuccessful();
					SkillContactUtil.apply(hit);
					return true;
				}, HitboxPurpose.MELEE);
		var hitbox = HitboxManager.create(template, level, center, 1, runtime);
		hitbox.setSource(player);
		hitbox.activate();
	}
}
