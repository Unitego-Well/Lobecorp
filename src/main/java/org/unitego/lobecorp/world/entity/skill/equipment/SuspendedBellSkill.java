package org.unitego.lobecorp.world.entity.skill.equipment;

import com.geckolib.animatable.GeoItem;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;

public class SuspendedBellSkill extends EntitySkill<Player> {
	public static final Identifier RELEASE = Lobecorp.id("bell/release");
	public static final Identifier FOLD = Lobecorp.id("bell/fold");
	private static final TypedDataKey<String> MOTION = TypedDataKey.create();
	private static final TypedDataKey<Boolean> CONTACTED = TypedDataKey.create();
	private static final TypedDataKey<Long> GEO_INSTANCE = TypedDataKey.create();
	private static final TypedDataKey<LcAnimationInstance> PLAYER_ANIMATION = TypedDataKey.create();

	public SuspendedBellSkill(Properties properties) {
		super(properties);
	}

	public static String motion(EntitySkillRuntime<?> runtime) {
		var current = runtime.getData(MOTION);
		return current == null && runtime.skill() instanceof ConfiguredSkill<?> configured
				? configured.parameters().action() : current == null ? "" : current;
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		if (runtime.weaponSource() == null || !runtime.weaponSource().valid(player)) {
			return false;
		}
		if (motion(runtime).equals("brace")) {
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
				|| runtime.state() == EntitySkillRuntime.SkillState.WINDUP && motion(runtime).equals("a2")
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
		if (motion.equals("throw") || motion.equals("ground_cast")) {
			runtime.emit(new SkillFact("throw", null, player.getEyePosition()));
		} else if (motion.equals("recall")) {
			runtime.emit(new SkillFact("recall", null, player.position()));
		} else if (motion.equals("dive")) {
			runtime.emit(new SkillFact("fall", null, player.position()));
		}
	}

	@Override
	public boolean onControl(Player player, EntitySkillRuntime<Player> runtime, Identifier action) {
		if (action.equals(RELEASE) && motion(runtime).equals("dive") && !player.onGround()) {
			runtime.emit(new SkillFact("throw_down", null, player.getEyePosition()));
			runtime.emit(new SkillFact("abort_fall", null, player.position()));
			runtime.setData(MOTION, "throw");
			runtime.setTicksLeft(EntitySkillUtil.scaledTicks(runtime, 6));
			animate(player, runtime);
			return true;
		}
		if (action.equals(FOLD) && motion(runtime).equals("a2")
				&& runtime.state() == EntitySkillRuntime.SkillState.ACTIVE && runtime.activeTicks() < 3
				&& runtime.getData(CONTACTED) == null) {
			runtime.setData(MOTION, "fold");
			animate(player, runtime);
			return true;
		}
		if (action.equals(RELEASE) && (motion(runtime).equals("charge") || motion(runtime).equals("brace"))) {
			var input = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
			var head = SuspendedBellHead.find(player, runtime.weaponSource().hand());
			if (motion(runtime).equals("brace") && (head == null || !head.anchored())) {
				org.unitego.lobecorp.util.entity.skill.EntitySkillUtil.endRuntime(runtime);
				return true;
			}
			String next = motion(runtime).equals("charge") ? input.shift ? "spin" : "a1"
					: !player.onGround() && input.shift && input.pitch > 45 && head.position().y < player.getY()
					? "dive" : "reel";
			runtime.setData(MOTION, next);
			runtime.setState(EntitySkillRuntime.SkillState.ACTIVE);
			runtime.setTicksLeft(EntitySkillUtil.scaledTicks(runtime, next.equals("dive") ? 30 : 8));
			if (next.equals("dive") || next.equals("reel")) {
				runtime.emit(new SkillFact("pull", null, player.position()));
			} else if (next.equals("recall")) {
				runtime.emit(new SkillFact("recall", null, player.position()));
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
		if (runtime.activeTicks() == 3 && !motion.equals("charge") && !motion.equals("brace")
				&& !motion.equals("dive") && !motion.equals("reel") && !motion.equals("throw")
				&& !motion.equals("ground_cast") && !motion.equals("recall")) {
			contact(player, runtime);
		}
		if (motion.equals("brace") && !player.level().isClientSide()
				&& SuspendedBellHead.find(player, runtime.weaponSource().hand()) == null) {
			org.unitego.lobecorp.util.entity.skill.EntitySkillUtil.endRuntime(runtime);
			return;
		}
		if (motion.equals("brace") && !player.onGround()) {
			runtime.emit(new SkillFact("swing", null, player.position()));
		}
		if (motion(runtime).equals("dive") && player.onGround()) {
			runtime.setData(MOTION, "land");
			runtime.emit(new SkillFact("land", null, player.position()));
			runtime.setTicksLeft(1);
			animate(player, runtime);
		}
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
		stopAnimation(player, runtime);
	}

	@Override
	public void onCancel(Player player, EntitySkillRuntime<Player> runtime) {
		if (motion(runtime).equals("dive")) {
			runtime.emit(new SkillFact("abort_fall", null, player.position()));
		}
		stopAnimation(player, runtime);
	}

	@Override
	public net.minecraft.nbt.CompoundTag snapshot(EntitySkillRuntime<?> runtime) {
		var tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("motion", motion(runtime));
		tag.putBoolean("contacted", Boolean.TRUE.equals(runtime.getData(CONTACTED)));
		return tag;
	}

	@Override
	@SuppressWarnings("unchecked")
	public void restore(EntitySkillRuntime<?> runtime, net.minecraft.nbt.CompoundTag state) {
		var next = state.getStringOr("motion", motion(runtime));
		boolean changed = !next.equals(motion(runtime));
		runtime.setData(MOTION, next);
		if (state.getBooleanOr("contacted", false)) {
			runtime.setData(CONTACTED, true);
		}
		boolean baseline = !runtime.receivedCallback(org.unitego.lobecorp.network.tc.EntitySkillSyncPayload.Callback.WINDUP_START);
		if ((changed || baseline) && runtime.owner() instanceof Player player) {
			animate(player, (EntitySkillRuntime<Player>) runtime);
			if (baseline && player.level().isClientSide() && runtime.getData(GEO_INSTANCE) != null
					&& runtime.weaponSource().weapon() instanceof EgoWeaponItem item) {
				var manager = item.getAnimatableInstanceCache().getManagerForId(runtime.getData(GEO_INSTANCE));
				var controller = manager.getAnimationControllers().get("weapon");
				if (controller != null) {
					controller.setAnimationTime(runtime.elapsedTicks() / 20.0);
				}
				runtime.observeCallback(org.unitego.lobecorp.network.tc.EntitySkillSyncPayload.Callback.WINDUP_START);
			}
		}
	}

	private static void animate(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level() instanceof ServerLevel) {
			stopPlayerAnimation(runtime);
			var animation = LcServerAnimations.play(player, Lobecorp.id("equipment/suspended_bell/player/" + motion(runtime)));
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
			item.triggerAnim(player, instance, "weapon", motion(runtime));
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
		var configured = (ConfiguredSkill<?>) runtime.skill();
		double range = configured.parameters().range();
		var center = motion(runtime).equals("spin") ? player.position().add(0, player.getBbHeight() * .5, 0)
				: player.getEyePosition().add(player.getLookAngle().scale(range * .5));
		var template = new HitboxTemplate(new BoxSize(range, range, range),
				target -> target instanceof LivingEntity living && EgoEquipmentUtil.accepts(player, living, source.weapon()),
				hit -> {
					runtime.setData(CONTACTED, true);
					runtime.markSuccessful();
					runtime.emit(new SkillFact("contact", hit.target(), hit.target().position()));
					return true;
				});
		var hitbox = HitboxManager.create(template, level, center, 1, runtime);
		hitbox.setSource(player);
		hitbox.activate();
	}
}
