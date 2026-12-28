package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.resources.Identifier;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.network.tc.weapon.SolemnShotPayload;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.state.EntityStateHandle;
import org.unitego.lobecorp.world.entity.state.EntityStates;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.component.weapon.HitscanShotComponent;

import java.util.Set;
import java.util.function.Supplier;

import static org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions.*;

public class SolemnLamentSkill extends AimedWeaponSkill {
	public static final Identifier FIRE = Lobecorp.id("solemn_lament/fire");
	public static final Identifier LOWER = Lobecorp.id("solemn_lament/lower");
	private static final TypedDataKey<Session> SESSION = TypedDataKey.create();
	private static final double FIRE_READY_TICKS = 0.41667 * LcAnimationInstance.TICKS_PER_SECOND - 4;
	private static final double SINGLE_SHOT_TICKS = 0.5 * LcAnimationInstance.TICKS_PER_SECOND;
	private static final double DOUBLE_SHOT_TICKS = 0.625 * LcAnimationInstance.TICKS_PER_SECOND - 3;
	private static final int SINGLE_LOWER_TICKS = 16;
	private static final int DOUBLE_LOWER_TICKS = 14;
	private static final int MAIN_SHOT_TICK = 2;
	/// 圣宣射线的判定半径，单位为格。
	private static final double HIT_RADIUS = 0.12;

	public SolemnLamentSkill(Properties properties) {
		super(properties);
	}

	public static HitscanShotComponent shot(Supplier<SimpleParticleType> particle) {
		return new HitscanShotComponent(false, HIT_RADIUS, particle);
	}

	public static boolean matches(ItemStack stack) {
		return IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon weapon && weapon.equipment().aimSkill().get().logic() instanceof SolemnLamentSkill;
	}

	public static boolean primaryInput(Player player, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND || !matches(player.getMainHandItem());
	}

	@Override
	public boolean acceptsInput(Player player, InteractionHand hand) {
		return primaryInput(player, hand);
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
		return source != null && source.valid(player) && primaryInput(player, source.hand())
				&& EntitySkillUtil.getActiveSkills(player).stream().noneMatch(other -> other != runtime
				&& !other.isOrdinaryWeaponRecovery() && other.skill().logic() instanceof SolemnLamentSkill);
	}

	@Override
	public void onWindupStart(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level() instanceof ServerLevel && runtime.weaponSource() != null) {
			var session = new Session(player, runtime.weaponSource());
			runtime.setData(SESSION, session);
			session.play(player, Phase.AIM);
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
		var session = runtime.getData(SESSION);
		if (session == null || !session.valid(player)) {
			return false;
		}
		if (LOWER.equals(action)) {
			session.released = true;
			session.advance(player, runtime, level);
			return true;
		}
		session.advance(player, runtime, level);
		if (session.released || session.phase != Phase.AIM || !session.canFire(player)
				|| !player.isUsingItem() || player.getUsedItemHand() != session.primary.hand()) {
			return false;
		}
		session.play(player, Phase.FIRE);
		session.secondPending = session.other != null;
		fire(player, level, session.other != null ? session.other : session.primary);
		return true;
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level() instanceof ServerLevel level) {
			var session = runtime.getData(SESSION);
			if (session == null || !session.valid(player)) {
				EntitySkillUtil.cancelRuntime(player, runtime, true);
				return;
			}
			session.released |= !player.isUsingItem() || player.getUsedItemHand() != session.primary.hand();
			session.advance(player, runtime, level);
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
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		var session = runtime.getData(SESSION);
		if (session != null) {
			session.facing.remove();
			if (player.getUseItem() == player.getItemInHand(session.primary.hand()) && matches(player.getUseItem())) {
				player.stopUsingItem();
			}
		}
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
		var session = runtime.removeData(SESSION);
		if (session != null) {
			session.stop();
		}
	}

	private static void fire(Player player, ServerLevel level, WeaponSkillSource source) {
		shoot(player, level, source);
		var arm = source.hand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SolemnShotPayload(player.getId(),
				arm == HumanoidArm.LEFT, source.stack().getItem()));
	}

	private enum Phase { AIM, FIRE }

	private static class Session {
		private final WeaponSkillSource primary;
		private final @Nullable WeaponSkillSource other;
		private final boolean mirrored;
		private final Set<LcHeldItemTrack> itemTracks;
		private Phase phase = Phase.AIM;
		private long started;
		private double rate = 1;
		private boolean raised;
		private boolean released;
		private boolean secondPending;
		private final EntityStateHandle facing;
		private @Nullable LcAnimationInstance posture;
		private @Nullable LcAnimationInstance shot;

		private Session(Player player, WeaponSkillSource primary) {
			this.primary = primary;
			facing = EntityStates.push(player, EntityStateTypes.ALIGN_BODY_TO_HEAD, true);
			var off = player.getOffhandItem();
			other = primary.hand() == InteractionHand.MAIN_HAND && ItemHands.canUse(player, InteractionHand.OFF_HAND)
					&& matches(off) && IEgoWeapon.provider(off.getItem()) instanceof IEgoWeapon weapon && weapon.canUse(player, off)
					? new WeaponSkillSource(weapon, InteractionHand.OFF_HAND, off) : null;
			var arm = LcHeldItemTrack.arm(player, primary.hand());
			mirrored = arm == HumanoidArm.LEFT;
			var primaryTrack = LcHeldItemTrack.capture(arm, primary.stack());
			itemTracks = other == null ? Set.of(primaryTrack)
					: Set.of(primaryTrack, LcHeldItemTrack.capture(arm.getOpposite(), other.stack()));
		}

		private boolean valid(Player player) {
			return primary.valid(player) && (other == null || other.valid(player));
		}

		private double elapsed(Player player) {
			return (player.level().getGameTime() - started) * rate;
		}

		private boolean canFire(Player player) {
			return raised || elapsed(player) >= FIRE_READY_TICKS;
		}

		private void advance(Player player, EntitySkillRuntime<Player> runtime, ServerLevel level) {
			double ticks = elapsed(player);
			switch (phase) {
				case AIM -> {
					if (released) {
						lower(player, runtime);
					}
				}
				case FIRE -> {
					if (secondPending && ticks >= MAIN_SHOT_TICK) {
						secondPending = false;
						fire(player, level, primary);
					}
					if (ticks >= (other == null ? SINGLE_SHOT_TICKS : DOUBLE_SHOT_TICKS)) {
						if (other == null) {
							stopShot();
						} else {
							// 双持射击在逻辑结束后继续播完，随后由播放实例自行停止。
							shot = null;
						}

						if (released) {
							lower(player, runtime);
						} else {
							phase = Phase.AIM;
							raised = true;
						}
					}
				}
			}
		}

		private void stop() {
			stopShot();
			if (posture != null) {
				posture.stop();
				posture = null;
			}
		}

		private void lower(Player player, EntitySkillRuntime<Player> runtime) {
			if (posture != null) {
				posture.stop();
			}
			posture = LcServerAnimations.playHeld(player, other != null ? SOLEMN_DOUBLE_END : mirrored ? SOLEMN_LEFT_END : SOLEMN_SINGLE_END,
					itemTracks);
			EntitySkillUtil.endRuntime(runtime, other == null ? SINGLE_LOWER_TICKS : DOUBLE_LOWER_TICKS);
		}

		private void stopShot() {
			if (shot != null) {
				shot.stop();
				shot = null;
			}
		}

		private void play(Player player, Phase next) {
			phase = next;
			rate = primary.weapon().cadence().animationRate(player, primary.hand());
			if (other != null) {
				double otherRate = other.weapon().cadence().animationRate(player, other.hand());
				rate = next == Phase.FIRE ? (rate + otherRate) / 2.0 : Math.min(rate, otherRate);
			}
			started = player.level().getGameTime();
			LcAnimationDefinitionRef definition = switch (next) {
				case AIM -> other != null ? SOLEMN_DOUBLE_AIM : mirrored ? SOLEMN_LEFT_AIM : SOLEMN_SINGLE_AIM;
				case FIRE -> other != null ? SOLEMN_DOUBLE_SHOT : mirrored ? SOLEMN_LEFT_SHOT : SOLEMN_SINGLE_SHOT;
			};
			if (next == Phase.FIRE) {
				shot = LcServerAnimations.playHeld(player, definition, itemTracks);
				if (shot != null) {
					shot.setSpeed(rate);
					if (other != null) {
						shot.stopAfterFirstPass();
					}
				}
			} else {
				if (posture != null) {
					posture.stop();
				}
				posture = LcServerAnimations.playHeld(player, definition, itemTracks);
				if (posture != null) {
					posture.setSpeed(rate);
				}
			}
		}
	}
}
