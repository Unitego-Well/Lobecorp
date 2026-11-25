package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.state.EntityStateHandle;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;
import org.unitego.lobecorp.world.entity.state.EntityStates;

import static org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions.*;

public class MagicBulletSkill extends AimedWeaponSkill {
	private static final Identifier FIRE = Lobecorp.id("magic_bullet/fire");
	private static final Identifier LOWER = Lobecorp.id("magic_bullet/lower");
	private static final TypedDataKey<Aim> AIM = TypedDataKey.create();
	private static final int LOWER_TICKS = 7;

	public MagicBulletSkill(Properties properties) {
		super(properties);
	}

	@Override
	public Identifier fireControl() {
		return FIRE;
	}

	@Override
	public Identifier lowerControl() {
		return LOWER;
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		return source != null && source.valid(player) && source.weapon().attackDefinition().allows(source.hand());
	}

	@Override
	public void onWindupStart(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level() instanceof ServerLevel && runtime.weaponSource() != null) {
			runtime.setData(AIM, new Aim(player, runtime.weaponSource()));
		}
	}

	@Override
	public boolean onControl(Player player, EntitySkillRuntime<Player> runtime, Identifier action) {
		if (!FIRE.equals(action) && !LOWER.equals(action)) {
			return super.onControl(player, runtime, action);
		}

		if (runtime.isOrdinaryWeaponRecovery()) {
			return false;
		}

		if (!(player.level() instanceof ServerLevel level)) {
			return true;
		}

		var aim = runtime.getData(AIM);
		if (aim == null || !aim.source.valid(player)) {
			return false;
		}

		if (LOWER.equals(action)) {
			aim.released = true;
			aim.tryLower(player, runtime);
			return true;
		}

		if (aim.released || !aim.usingWeapon(player) || aim.shooting()
				|| level.getGameTime() < aim.nextShot
				|| aim.posture != null && !aim.posture.completedFirstPass()) {
			return false;
		}

		double rate = aim.source.weapon().cadence().animationRate(player, aim.source.hand());
		aim.shot = LcServerAnimations.playHeld(player, aim.mirrored ? MAGIC_BULLET_FIRE_2_LEFT : MAGIC_BULLET_FIRE_2,
				aim.source.hand(), aim.source.stack());
		if (aim.shot != null) {
			aim.shot.setSpeed(rate);
		}
		aim.nextShot = level.getGameTime() + aim.source.weapon().cadence().interval(player, aim.source.hand());
		shoot(player, level, aim.source);
		return true;
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level().isClientSide()) {
			return;
		}

		var aim = runtime.getData(AIM);
		if (aim == null || !aim.source.valid(player)) {
			EntitySkillUtil.cancelRuntime(player, runtime, true);
			return;
		}
		aim.released |= !aim.usingWeapon(player);
		aim.tryLower(player, runtime);
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		var aim = runtime.getData(AIM);
		if (aim != null) {
			aim.facing.remove();
			if (aim.usingWeapon(player) && aim.source.valid(player)) {
				player.stopUsingItem();
			}
		}
	}

	@Override
	public void onCancel(Player player, EntitySkillRuntime<Player> runtime) {
		if (!runtime.isOrdinaryWeaponRecovery()) {
			onEnd(player, runtime);
		}
		onRecoveryEnd(player, runtime);
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
		var aim = runtime.removeData(AIM);
		if (aim != null) {
			aim.stopPosture();
			if (aim.shot != null) {
				aim.shot.stop();
			}
		}
	}

	private static class Aim {
		private final WeaponSkillSource source;
		private final EntityStateHandle facing;
		private final boolean mirrored;
		private @Nullable LcAnimationInstance posture;
		private @Nullable LcAnimationInstance shot;
		private long nextShot;
		private boolean released;

		private Aim(Player player, WeaponSkillSource source) {
			this.source = source;
			facing = EntityStates.push(player, EntityStateTypes.ALIGN_BODY_TO_HEAD, true);
			mirrored = LcHeldItemTrack.arm(player, source.hand()) == HumanoidArm.LEFT;
			posture = LcServerAnimations.playHeld(player, mirrored ? MAGIC_BULLET_FIRE_1_LEFT : MAGIC_BULLET_FIRE_1,
					source.hand(), source.stack());
			if (posture != null) {
				posture.setSpeed(source.weapon().cadence().animationRate(player, source.hand()));
			}
		}

		private boolean usingWeapon(Player player) {
			return player.isUsingItem() && player.getUsedItemHand() == source.hand();
		}

		private boolean shooting() {
			return shot != null && !shot.isStopped();
		}

		private void tryLower(Player player, EntitySkillRuntime<Player> runtime) {
			if (released && !shooting()) {
				stopPosture();
				LcServerAnimations.playHeld(player, mirrored ? MAGIC_BULLET_FIRE_3_LEFT : MAGIC_BULLET_FIRE_3,
						source.hand(), source.stack());
				EntitySkillUtil.endRuntime(runtime, LOWER_TICKS);
			}
		}

		private void stopPosture() {
			if (posture != null) {
				posture.stop();
				posture = null;
			}
		}
	}
}
