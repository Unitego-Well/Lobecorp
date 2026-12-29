package org.unitego.lobecorp.world.entity.skill.weapon;

import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.api.hitbox.AnimationHitboxes;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions.HandedMotion;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.MultiStageBasicSkill;
import org.unitego.lobecorp.world.entity.state.EntityStateHandle;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;
import org.unitego.lobecorp.world.entity.state.EntityStates;
import org.unitego.lobecorp.world.hitbox.HitboxHitMode;
import org.unitego.lobecorp.world.hitbox.HitboxHitPolicy;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.SkillAttackDefinition;
import org.unitego.seedoflight.api.animation.player.LcPlayerItemTransform;
import org.unitego.seedoflight.api.hitbox.BoxSize;
import org.unitego.seedoflight.api.transform.LcTransform;

/// 复用多段普攻状态机，十tick续段窗口由基类维护；各段命中读取服务端动画骨骼扫掠。
public class LifeForADaredevilSkill extends MultiStageBasicSkill<Player> {
	private static final TypedDataKey<Double> SPEED = TypedDataKey.create();
	private static final TypedDataKey<Integer> FADE = TypedDataKey.create();
	private static final TypedDataKey<LcAnimationInstance> ANIMATION = TypedDataKey.create();
	private static final TypedDataKey<EntityStateHandle> SLOT_LOCK = TypedDataKey.create();
	private static final TypedDataKey<EntityStateHandle> DROP_LOCK = TypedDataKey.create();
	private static final int[] DURATION = {10, 9, 19, 14, 13};
	private static final int[][] START = {{4}, {6}, {6, 16}, {9}, {6}};
	private static final int[][] END = {{6}, {8}, {9, 18}, {13}, {12}};

	public LifeForADaredevilSkill(Properties properties) {
		super(properties, 5);
	}

	@Override
	public boolean finishRecoveryOnMovement() {
		return true;
	}

	public static void begin(Player owner, EntitySkillRuntime<Player> runtime, HandedMotion motion,
	                         int fadeInTicks, int[] trajectorySamples, int duration, int[] starts, int[] ends, int[] maximum) {
		var source = runtime.weaponSource();
		var hand = source == null ? InteractionHand.MAIN_HAND : source.hand();
		var stack = source == null ? owner.getItemInHand(hand) : source.stack();
		var weapon = IEgoWeapon.require(stack.getItem());
		double speed = WeaponTimeScaleUtil.attackSpeed(owner, weapon);
		runtime.setData(SPEED, speed);
		int fade = (int) Math.ceil(fadeInTicks / speed);
		runtime.setData(FADE, fade);
		if (owner.level().isClientSide()) {
			return;
		}
		var arm = LcHeldItemTrack.arm(owner, hand);
		var animation = LcServerAnimations.playHeld(owner, motion.forArm(arm), Set.of(LcHeldItemTrack.capture(arm, stack)));
		if (animation == null || animation.isStopped()) {
			return;
		}
		animation.setSpeed(speed);
		var policy = animation.playerPolicy();
		if (policy != null) {
			animation.setPlayerPolicy(policy.withFadeTicks(fade, (int) Math.ceil(policy.transitions().fadeOutTicks() / speed)));
		}
		animation.freezeForTicks(fade);
		runtime.setData(ANIMATION, animation);
		if (runtime.getData(SLOT_LOCK) == null) {
			runtime.setData(SLOT_LOCK, EntityStates.push(owner, EntityStateTypes.BLOCK_SLOT_SWITCH, true));
		}
		if (runtime.getData(DROP_LOCK) == null) {
			runtime.setData(DROP_LOCK, EntityStates.push(owner, EntityStateTypes.BLOCK_ITEM_DROP, true));
		}
		var bone = LcPlayerItemTransform.bone(arm);
		for (int i = 0; i < starts.length; i++) {
			var template = new HitboxTemplate(new BoxSize(.7, .7, 2.2), entity -> entity instanceof LivingEntity target
					&& EgoWeaponUtil.accepts(owner, target, weapon), SkillContactUtil::apply, HitboxPurpose.MELEE);
			var hitbox = HitboxManager.create(template, (ServerLevel) owner.level(), owner.position(),
					(int) Math.ceil(duration / speed) + fade + 2, runtime);
			hitbox.setSource(owner);
			hitbox.setHitPolicy(new HitboxHitPolicy(HitboxHitMode.ONCE, 0, 1, maximum[i]));
			AnimationHitboxes.bind(animation, hitbox, bone, bone,
							new LcTransform(new Vec3(0, 0, .85), new Quaternionf(), new Vec3(1, 1, 1)), starts[i] / 20.0, ends[i] / 20.0)
					.setTrajectorySamples(trajectorySamples[i], motion == EgoWeaponAnimationDefinitions.DAREDEVIL_OPENING);
		}
	}

	public static int activeDuration(EntitySkillRuntime<Player> runtime, int ticks) {
		Double speed = runtime.getData(SPEED);
		Integer fade = runtime.getData(FADE);
		return Math.max(1, (int) Math.ceil(ticks / (speed == null ? 1 : speed)) - 1 + (fade == null ? 0 : fade));
	}

	public static void afterHitboxTick(Player owner) {
		for (var runtime : EntitySkillUtil.getActiveSkills(owner)) {
			if (!(runtime.skill().logic() instanceof LifeForADaredevilSkill)
					|| runtime.state() != EntitySkillRuntime.SkillState.ACTIVE) {
				continue;
			}

			var animation = runtime.getData(ANIMATION);
			var ends = END[runtime.sequenceStage()];
			if (animation == null || animation.isStopped() || animation.timeSeconds() >= ends[ends.length - 1] / 20.0) {
				EntitySkillUtil.endRuntime(runtime);
			}
		}
	}

	public static void finish(Player owner, EntitySkillRuntime<Player> runtime) {
		if (owner.level().isClientSide()) {
			return;
		}
		releaseControls(runtime);
		var animation = runtime.removeData(ANIMATION);
		if (animation != null) {
			animation.stop();
		}
	}

	protected static void beginRecovery(EntitySkillRuntime<Player> runtime) {
		releaseControls(runtime);
		var animation = runtime.getData(ANIMATION);
		if (animation != null) {
			animation.retireVisual();
		}
	}

	private static void releaseControls(EntitySkillRuntime<Player> runtime) {
		var slotLock = runtime.removeData(SLOT_LOCK);
		if (slotLock != null) {
			slotLock.remove();
		}
		var dropLock = runtime.removeData(DROP_LOCK);
		if (dropLock != null) {
			dropLock.remove();
		}
	}

	@Override
	public double timeScale(Player owner, EntitySkillRuntime<Player> runtime) {
		return WeaponTimeScaleUtil.attackSpeed(owner, runtime);
	}

	@Override
	public boolean canUse(Player owner, EntitySkillRuntime<Player> runtime) {
		return IEgoWeapon.provider(owner.getMainHandItem().getItem()) instanceof IEgoWeapon weapon
				&& weapon.attackDefinition() instanceof SkillAttackDefinition component
				&& component.owns(this) && weapon.canUse(owner);
	}

	@Override
	public void onWindupStart(Player owner, EntitySkillRuntime<Player> runtime) {
		int stage = runtime.sequenceStage();
		begin(owner, runtime, EgoWeaponAnimationDefinitions.DAREDEVIL_COMBO.get(stage),
				stage == 0 ? 1 : 3, stage == 2 ? new int[]{10, 10} : new int[]{5, 5},
				DURATION[stage], START[stage], END[stage], new int[]{5, 5});
		runtime.setTicksLeft(activeDuration(runtime, START[stage][0]));
	}


	@Override
	public void onActivate(Player owner, EntitySkillRuntime<Player> runtime) {
		runtime.setTicksLeft(-1);
	}


	@Override
	public void onTick(Player owner, EntitySkillRuntime<Player> runtime) {
		if (owner.level().isClientSide()) {
			return;
		}
		if (!canUse(owner, runtime)) {
			EntitySkillUtil.forceCancelSkill(owner, this);
		}
	}

	@Override
	public void onEnd(Player owner, EntitySkillRuntime<Player> runtime) {
		if (!owner.level().isClientSide()) {
			beginRecovery(runtime);
		}
	}


	@Override
	public void onCancel(Player owner, EntitySkillRuntime<Player> runtime) {
		LifeForADaredevilSkill.finish(owner, runtime);
	}

	@Override
	public void onRecoveryEnd(Player owner, EntitySkillRuntime<Player> runtime) {
		finish(owner, runtime);
	}

}
