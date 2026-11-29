package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.entity.skill.TheQueenOfHatredSkills;
import org.unitego.lobecorp.registry.world.entity.state.TheQueenOfHatredStates;
import org.unitego.lobecorp.util.entity.EntityFacingUtil;
import org.unitego.lobecorp.util.entity.ai.BrainUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.CataclysmBeamSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.ConvergentSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.HatredChargeSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.LaserSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.MarkSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.MonsterBiteSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.PurificationSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.RefractionSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.StarBeamSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.SweepSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.TailWhipSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.TeleportSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillCastRequest;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static net.minecraft.SharedConstants.TICKS_PER_SECOND;

/// 憎恶皇后的三阶段 Brain 行为调度、双模移动策略、闲置日常与世界文字弹幕控制。
public final class TheQueenOfHatredAi {
	private static final int CORE_ACTIVITY_PRIORITY = 0;
	private static final int IDLE_ACTIVITY_PRIORITY = 5;
	private static final int FIGHT_TARGET_CHECK_PRIORITY = 0;
	private static final int FIGHT_COMBAT_PRIORITY = 1;

	private static final double MELEE_RANGE = SweepSkill.MELEE_RANGE;
	private static final int MELEE_CLOSE_ENOUGH_DISTANCE = 2;
	private static final int SPIN_DEFENSE_TARGET_COUNT = 2;
	private static final int CONVERGENT_PHASE_ONE_TARGET_COUNT = 3;
	private static final int CONVERGENT_PHASE_TWO_TARGET_COUNT = 2;

	/// 传送仅作为极端超距或寻路卡死的非常规兜底。
	private static final double TELEPORT_EMERGENCY_DISTANCE = 24.0;
	private static final long TELEPORT_STUCK_THRESHOLD_TICKS = 60L;
	private static final double TELEPORT_TARGET_OFFSET = 3.5;
	private static final int TELEPORT_DESTINATION_DIRECTIONS = 8;
	private static final int TELEPORT_VERTICAL_SEARCH_DISTANCE = 2;

	/// 悬浮高度与游走参数。
	private static final double PREFERRED_HOVER_CLEARANCE = 2.2;
	private static final double MAXIMUM_HOVER_CLEARANCE = 4.0;
	private static final double HOVER_ASSIST_HEIGHT_DIFF = 2.5;
	private static final int HOVER_ASSIST_DURATION_TICKS = 70;
	private static final int STRAFE_SWITCH_MIN_TICKS = 45;
	private static final int STRAFE_SWITCH_MAX_TICKS = 90;
	private static final int PHASE_ONE_MONOLOGUE_INTERVAL_TICKS = 55;
	private static final int PHASE_TWO_MONOLOGUE_INTERVAL_TICKS = 38;
	private static final int PHASE_THREE_WHISPER_INTERVAL_TICKS = 45;

	/// 一阶段非战斗闲置参数（保留原有坐姿与边缘坐姿规则）。
	private static final float IDLE_STROLL_SPEED = 1.0F;
	private static final float RESTLESS_STROLL_SPEED = 1.15F;
	private static final float MONSTER_PROWL_SPEED = 1.25F;
	private static final int IDLE_STROLL_INTERVAL_TICKS = 10 * TICKS_PER_SECOND;
	private static final int RESTLESS_STROLL_INTERVAL_TICKS = 3 * TICKS_PER_SECOND;
	private static final int MINIMUM_IDLE_ACTION_INTERVAL_TICKS = 20 * TICKS_PER_SECOND;
	private static final int MAXIMUM_IDLE_ACTION_INTERVAL_TICKS = 40 * TICKS_PER_SECOND;
	private static final int REST_DURATION_TICKS = 55;
	private static final int TOSS_DURATION_TICKS = 2 * TICKS_PER_SECOND;
	private static final int MINIMUM_SITTING_DURATION_TICKS = 60 * TICKS_PER_SECOND;
	private static final int MAXIMUM_SITTING_DURATION_TICKS = 120 * TICKS_PER_SECOND;
	private static final int MINIMUM_IDLE_STROLL_DISTANCE = 2;
	private static final int MAXIMUM_IDLE_STROLL_DISTANCE = 6;
	private static final int IDLE_STROLL_VERTICAL_DISTANCE = 1;
	private static final int IDLE_STROLL_DESTINATION_ATTEMPTS = 8;
	private static final double MINIMUM_IDLE_STROLL_DISTANCE_SQUARED =
			MINIMUM_IDLE_STROLL_DISTANCE * MINIMUM_IDLE_STROLL_DISTANCE;
	private static final double MAXIMUM_IDLE_STROLL_DISTANCE_SQUARED =
			MAXIMUM_IDLE_STROLL_DISTANCE * MAXIMUM_IDLE_STROLL_DISTANCE;
	private static final double GROUND_CHECK_EPSILON = 1.0E-5D;
	private static final double SITTING_EDGE_OVERHANG = 0.1D;
	private static final int MINIMUM_LOOK_ANGLE = 45;
	private static final int MAXIMUM_LOOK_ANGLE = 90;
	private static final int MINIMUM_IDLE_LOOK_TICKS = TICKS_PER_SECOND;
	private static final int MAXIMUM_IDLE_LOOK_TICKS = 2 * TICKS_PER_SECOND;
	private static final float RANDOM_LOOK_MAXIMUM_YAW = 180.0F;
	private static final float RANDOM_LOOK_MINIMUM_PITCH = -30.0F;
	private static final float RANDOM_LOOK_MAXIMUM_PITCH = 30.0F;
	private static final int MINIMUM_IDLE_WAIT_TICKS = TICKS_PER_SECOND;
	private static final int MAXIMUM_IDLE_WAIT_TICKS = 2 * TICKS_PER_SECOND;
	private static final int IDLE_STROLL_WEIGHT = 40;
	private static final int IDLE_LOOK_ENTITY_WEIGHT = 15;
	private static final int IDLE_LOOK_DIRECTION_WEIGHT = 3;
	private static final int IDLE_STOP_WEIGHT = 10;

	/// 三阶段独立行为配置，后续增改技能与节奏只需调整对应阶段。
	private static final PhaseProfile PHASE_ONE_PROFILE = new PhaseProfile(
			true, false, 8.0, 15.0, 15, 25, 0, 0, 1.0F, 0.34, true, 240);
	private static final PhaseProfile PHASE_TWO_PROFILE = new PhaseProfile(
			false, true, 3.0, 10.0, 4, 10, 3, 18, 1.35F, 0.42, false, 80);
	private static final PhaseProfile PHASE_THREE_PROFILE = new PhaseProfile(
			false, false, 0.0, 4.5, 2, 6, 0, 0, 1.45F, 0.0, false, 60);

	private static final Brain.Provider<TheQueenOfHatred> BRAIN_PROVIDER =
			BrainUtil.provider(TheQueenOfHatredAi::getActivities)
					.addMemoryTypes(
							MemoryModuleType.LOOK_TARGET,
							MemoryModuleType.WALK_TARGET,
							MemoryModuleType.ATTACK_TARGET,
							MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
							MemoryModuleType.HURT_BY
					)
					.addSensorTypes(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY)
					.build();

	private final TheQueenOfHatredCallouts callouts = new TheQueenOfHatredCallouts();
	private long nextIdleStrollGameTime;
	private long nextIdleActionGameTime;
	private long idleAnimationEndGameTime;
	private long sittingEndGameTime;
	private long sittingFadeOutEndGameTime;
	private BlockPos sittingEdgePathTarget;
	private Vec3 sittingEdgeApproachTarget;
	private float sittingEdgeApproachSpeedModifier;
	private float sittingEdgeFacingYaw;
	private boolean hasSittingEdgeFacingYaw;
	private boolean sittingEdgeFacingLocked;
	private boolean sittingEdgeApproachingDirectly;

	private long combatStartGameTime;
	private long nextSkillDecisionGameTime;
	private long breatherEndGameTime;
	private long hoverAssistEndGameTime;
	private long nextStrafeSwitchGameTime;
	private long nextCombatMonologueGameTime;
	private int strafeDirection = 1;
	private int phaseTwoBurstCount;
	private boolean inCombat;
	/// 预留给第二步的二阶段入场 8 道绿午夜球形激光钩子。
	private boolean pendingPhaseTwoEntryBurst;

	TheQueenOfHatredAi() {
	}

	public static Brain<TheQueenOfHatred> makeBrain(TheQueenOfHatred queen, Brain.Packed packedBrain) {
		return BRAIN_PROVIDER.makeBrain(queen, packedBrain);
	}

	private static PhaseProfile profileFor(TheQueenOfHatred queen) {
		return switch (queen.getPhase()) {
			case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_PROFILE;
			case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_PROFILE;
			default -> PHASE_ONE_PROFILE;
		};
	}

	private static List<ActivityData<TheQueenOfHatred>> getActivities(TheQueenOfHatred owner) {
		return List.of(
				ActivityData.create(Activity.CORE, CORE_ACTIVITY_PRIORITY, ImmutableList.of(
						new LookAtTargetSink(MINIMUM_LOOK_ANGLE, MAXIMUM_LOOK_ANGLE),
						new MoveToTargetSink()
				)),
				ActivityData.create(Activity.IDLE, IDLE_ACTIVITY_PRIORITY, ImmutableList.of(
						StartAttacking.create((_, queen) -> selectInitialTarget(queen)),
						new RunOne<>(ImmutableList.of(
								Pair.of(walkToRandomDestination(), IDLE_STROLL_WEIGHT),
								Pair.of(lookAtRandomLivingEntity(), IDLE_LOOK_ENTITY_WEIGHT),
								Pair.of(lookInRandomDirection(), IDLE_LOOK_DIRECTION_WEIGHT),
								Pair.of(new RandomStopAndWaitBehavior(), IDLE_STOP_WEIGHT)
						))
				)),
				ActivityData.create(Activity.FIGHT, ImmutableList.of(
								Pair.of(FIGHT_TARGET_CHECK_PRIORITY, StopAttackingIfTargetInvalid.create()),
								Pair.of(FIGHT_COMBAT_PRIORITY, combatDecision())
						), Set.of(Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)),
						Set.of(MemoryModuleType.ATTACK_TARGET))
		);
	}

	private static Optional<LivingEntity> selectInitialTarget(TheQueenOfHatred queen) {
		NearestVisibleLivingEntities visible = queen.getBrain()
				.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
				.orElse(NearestVisibleLivingEntities.empty());
		var marked = visible.findClosest(candidate -> queen.isHatedTarget(candidate)
				&& candidate.hasEffect(LcMobEffects.HATRED_MARK));
		return marked.isPresent() ? marked : visible.findClosest(queen::isHatedTarget);
	}

	private static OneShot<TheQueenOfHatred> combatDecision() {
		return BehaviorBuilder.create(instance -> instance.group(
				instance.present(MemoryModuleType.ATTACK_TARGET)
		).apply(instance, targetMemory -> (level, queen, gameTime) -> {
			TheQueenOfHatredAi ai = queen.ai();
			queen.cancelConductorSitting();
			LivingEntity attackTarget = ai.resolveCombatTarget(queen, instance.get(targetMemory));
			if (attackTarget != instance.get(targetMemory)) {
				targetMemory.set(attackTarget);
			}

			PhaseProfile profile = profileFor(queen);
			if (!ai.inCombat) {
				ai.onEnterCombat(queen, attackTarget, gameTime);
			}

			if (ai.pendingPhaseTwoEntryBurst && queen.getPhase() == TheQueenOfHatred.PHASE_TWO) {
				return ai.handlePhaseTwoEntryHook(queen, attackTarget, gameTime);
			}

			var active = EntitySkillUtil.getActiveSkills(queen);
			if (active.stream().anyMatch(runtime -> !runtime.isInterruptibleBySkill())) {
				if (active.stream().anyMatch(EntitySkillRuntime::usesMeleeControls)
						&& active.stream().noneMatch(runtime -> runtime.skill().locksNavigation())) {
					if (queen.isHovering()) {
						ai.updateHoverMovement(queen, attackTarget, profile, gameTime, true);
					} else {
						BehaviorUtils.setWalkAndLookTargetMemories(queen, attackTarget,
								profile.groundChaseSpeed, MELEE_CLOSE_ENOUGH_DISTANCE);
					}
				}
				return false;
			}

			if (ai.breatherEndGameTime > 0L) {
				if (gameTime < ai.breatherEndGameTime) {
					queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
					queen.getNavigation().stop();
					queen.setHoverVelocity(Vec3.ZERO);
					return false;
				}
				ai.breatherEndGameTime = 0L;
				queen.stopServerActionAnimation();
			}

			ai.updateCombatMovement(queen, attackTarget, profile, gameTime);

			if (gameTime >= ai.nextCombatMonologueGameTime) {
				CalloutEvent monologue = switch (queen.getPhase()) {
					case TheQueenOfHatred.PHASE_TWO -> CalloutEvent.PHASE_TWO_MONOLOGUE;
					case TheQueenOfHatred.PHASE_THREE -> CalloutEvent.PHASE_THREE_WHISPER;
					default -> CalloutEvent.PHASE_ONE_MONOLOGUE;
				};
				int interval = switch (queen.getPhase()) {
					case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_MONOLOGUE_INTERVAL_TICKS;
					case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_WHISPER_INTERVAL_TICKS;
					default -> PHASE_ONE_MONOLOGUE_INTERVAL_TICKS;
				};
				ai.callouts.emit(queen, monologue, attackTarget, false);
				ai.nextCombatMonologueGameTime = gameTime + interval;
			}

			if (gameTime < ai.nextSkillDecisionGameTime) {
				return false;
			}

			boolean started = ai.castCombatSkill(level, queen, attackTarget, profile, gameTime);
			if (started) {
				int gap = Mth.nextInt(queen.getRandom(), profile.minSkillGapTicks, profile.maxSkillGapTicks);
				ai.nextSkillDecisionGameTime = gameTime + gap;
			}
			return started;
		}));
	}

	private void onEnterCombat(TheQueenOfHatred queen, LivingEntity target, long gameTime) {
		inCombat = true;
		combatStartGameTime = gameTime;
		nextSkillDecisionGameTime = gameTime + 6L;
		phaseTwoBurstCount = 0;
		if (queen.getPhase() == TheQueenOfHatred.PHASE_ONE) {
			callouts.emit(queen, CalloutEvent.ENGAGE, target, true);
		}
	}

	private void onLeaveCombat(TheQueenOfHatred queen) {
		if (!inCombat && !queen.isHovering()) {
			return;
		}
		inCombat = false;
		combatStartGameTime = 0L;
		breatherEndGameTime = 0L;
		hoverAssistEndGameTime = 0L;
		phaseTwoBurstCount = 0;
		queen.setHovering(false);
		queen.setHoverVelocity(Vec3.ZERO);
	}

	/// 二阶段入场钩子：仅触发一次「爱恨穹光」8 道绿午夜球形旋转激光大招。
	private boolean handlePhaseTwoEntryHook(TheQueenOfHatred queen, LivingEntity target, long gameTime) {
		queen.setHovering(true);
		double groundY = findGroundHeight(queen);
		double desiredY = groundY + PREFERRED_HOVER_CLEARANCE + 0.8;
		if (queen.getY() < desiredY - 0.6 && queen.isInPhaseTransitionInvulnerability()) {
			queen.setHoverVelocity(new Vec3(0.0, Mth.clamp((desiredY - queen.getY()) * 0.25, 0.05, 0.35), 0.0));
			EntityFacingUtil.aim(queen, target.getEyePosition(), false);
			return false;
		}

		queen.setHoverVelocity(Vec3.ZERO);
		pendingPhaseTwoEntryBurst = false;
		boolean started = EntitySkillUtil.cast(queen, TheQueenOfHatredSkills.HELIX_BEAM.get()).started();
		if (!started) {
			queen.setHovering(false);
		}
		return started;
	}

	private LivingEntity resolveCombatTarget(TheQueenOfHatred queen, LivingEntity current) {
		if (current.hasEffect(LcMobEffects.HATRED_MARK)) {
			return current;
		}
		NearestVisibleLivingEntities visible = queen.getBrain()
				.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
				.orElse(NearestVisibleLivingEntities.empty());
		return visible.findClosest(candidate -> queen.isHatedTarget(candidate)
						&& candidate.hasEffect(LcMobEffects.HATRED_MARK))
				.orElse(current);
	}

	private void updateCombatMovement(TheQueenOfHatred queen, LivingEntity target, PhaseProfile profile, long gameTime) {
		if (profile.combatHoverPrimary) {
			queen.setHovering(true);
			updateHoverMovement(queen, target, profile, gameTime, false);
			return;
		}

		if (profile.combatHoverAssist) {
			boolean targetHigh = target.getY() - queen.getY() >= HOVER_ASSIST_HEIGHT_DIFF;
			boolean pathStuck = isPathStuck(queen, gameTime, 30L);
			if (targetHigh || pathStuck) {
				hoverAssistEndGameTime = Math.max(hoverAssistEndGameTime, gameTime + HOVER_ASSIST_DURATION_TICKS);
			}
			if (gameTime < hoverAssistEndGameTime) {
				queen.setHovering(true);
				updateHoverMovement(queen, target, profile, gameTime, false);
				return;
			}
		}

		queen.setHovering(false);
		BehaviorUtils.setWalkAndLookTargetMemories(queen, target,
				profile.groundChaseSpeed, MELEE_CLOSE_ENOUGH_DISTANCE);
	}

	private void updateHoverMovement(TheQueenOfHatred queen, LivingEntity target, PhaseProfile profile,
	                                 long gameTime, boolean closeIn) {
		if (gameTime >= nextStrafeSwitchGameTime) {
			strafeDirection = queen.getRandom().nextBoolean() ? 1 : -1;
			nextStrafeSwitchGameTime = gameTime
					+ Mth.nextInt(queen.getRandom(), STRAFE_SWITCH_MIN_TICKS, STRAFE_SWITCH_MAX_TICKS);
		}

		Vec3 toTarget = target.position().subtract(queen.position());
		Vec3 horizontal = new Vec3(toTarget.x, 0.0, toTarget.z);
		double horizontalDist = horizontal.length();
		Vec3 forward = horizontalDist > 1.0E-4 ? horizontal.scale(1.0 / horizontalDist)
				: Vec3.directionFromRotation(0.0F, queen.getYRot());
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x).scale(strafeDirection);

		Vec3 desiredHorizontal;
		if (closeIn) {
			desiredHorizontal = forward.scale(profile.hoverSpeed);
		} else if (horizontalDist < profile.preferredMinRange) {
			desiredHorizontal = forward.scale(-profile.hoverSpeed * 0.85).add(right.scale(profile.hoverSpeed * 0.55));
		} else if (horizontalDist > profile.preferredMaxRange) {
			desiredHorizontal = forward.scale(profile.hoverSpeed).add(right.scale(profile.hoverSpeed * 0.25));
		} else {
			desiredHorizontal = right.scale(profile.hoverSpeed * 0.72);
		}

		double groundY = findGroundHeight(queen);
		double desiredY = Math.max(groundY + PREFERRED_HOVER_CLEARANCE, target.getY() + 1.4);
		desiredY = Math.min(desiredY, groundY + MAXIMUM_HOVER_CLEARANCE + Math.max(0.0, target.getY() - groundY));
		double vy = Mth.clamp((desiredY - queen.getY()) * 0.18, -0.25, 0.28);

		queen.setHoverVelocity(new Vec3(desiredHorizontal.x, vy, desiredHorizontal.z));
		queen.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
		queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		queen.getNavigation().stop();
	}

	private static double findGroundHeight(TheQueenOfHatred queen) {
		BlockPos.MutableBlockPos cursor = queen.blockPosition().mutable();
		int minY = Math.max(queen.level().getMinY(), cursor.getY() - 12);
		while (cursor.getY() > minY) {
			BlockState state = queen.level().getBlockState(cursor);
			VoxelShape shape = state.getCollisionShape(queen.level(), cursor);
			if (!shape.isEmpty()) {
				return cursor.getY() + shape.max(Direction.Axis.Y);
			}
			cursor.move(Direction.DOWN);
		}
		return queen.getY() - PREFERRED_HOVER_CLEARANCE;
	}

	private boolean castCombatSkill(ServerLevel level, TheQueenOfHatred queen, LivingEntity target,
	                                PhaseProfile profile, long gameTime) {
		int phase = queen.getPhase();
		double distance = queen.distanceTo(target);
		boolean targetMarked = target.hasEffect(LcMobEffects.HATRED_MARK);

		// 1. 自保逻辑（仅一、二阶段；三阶段怪物放弃防御）
		if (phase < TheQueenOfHatred.PHASE_THREE) {
			if (PurificationSkill.needsPurification(queen)
					&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.PURIFICATION.get())) {
				return EntitySkillUtil.cast(queen, TheQueenOfHatredSkills.PURIFICATION.get()).started();
			}
			boolean needsReduction = !queen.hasEffect(LcMobEffects.QUEEN_DAMAGE_REDUCTION)
					&& (phase == TheQueenOfHatred.PHASE_ONE || queen.getHealth() <= queen.getMaxHealth() * 0.6F);
			if (needsReduction && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.DAMAGE_REDUCTION.get())) {
				return EntitySkillUtil.cast(queen, TheQueenOfHatredSkills.DAMAGE_REDUCTION.get()).started();
			}
		}

		// 2. 恶徒印记点名（一、二阶段）
		if (phase < TheQueenOfHatred.PHASE_THREE && !targetMarked
				&& distance <= MarkSkill.RANGE
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.MARK.get())) {
			boolean started = EntitySkillUtil.cast(queen, new EntitySkillCastRequest<>(
					TheQueenOfHatredSkills.MARK.get(), target, null)).started();
			if (started) {
				callouts.emit(queen, CalloutEvent.MARK_VILLAIN, target, true);
			}
			return started;
		}

		// 3. 传送应急兜底（常规战斗绝不主动选用）
		if ((distance >= TELEPORT_EMERGENCY_DISTANCE || isPathStuck(queen, gameTime, TELEPORT_STUCK_THRESHOLD_TICKS))
				&& !EntitySkillUtil.isOnCooldown(queen, TheQueenOfHatredSkills.TELEPORT.get())) {
			Vec3 destination = teleportDestination(queen, target);
			if (destination != null) {
				return EntitySkillUtil.cast(queen, new EntitySkillCastRequest<>(
						TheQueenOfHatredSkills.TELEPORT.get(), null, destination)).started();
			}
		}

		// 4. 人形终结技「以爱与恨之名（激光）」条件触发（三阶段改走怪物专属终末狂束）
		long combatElapsed = gameTime - combatStartGameTime;
		boolean laserReady = phase < TheQueenOfHatred.PHASE_THREE
				&& combatElapsed >= profile.laserCooldownThresholdTicks
				&& distance >= LaserSkill.MINIMUM_RANGE && distance <= LaserSkill.RANGE
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.LASER.get());
		if (laserReady && (phase >= TheQueenOfHatred.PHASE_TWO || targetMarked || queen.getRandom().nextFloat() < 0.25F)) {
			if (profile.combatHoverAssist) {
				hoverAssistEndGameTime = Math.max(hoverAssistEndGameTime, gameTime + 60L);
			}
			boolean started = EntitySkillUtil.cast(queen, new EntitySkillCastRequest<>(
					TheQueenOfHatredSkills.LASER.get(), target, null)).started();
			if (started) {
				callouts.emit(queen, phase == TheQueenOfHatred.PHASE_ONE
						? CalloutEvent.PHASE_ONE_LASER : CalloutEvent.PHASE_TWO_LASER, target, true);
				onOffensiveSkillCast(queen, profile, gameTime);
			}
			return started;
		}

		// 5. 按阶段独立技能池与权重选取
		return switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> selectPhaseTwoSkill(level, queen, target, distance, targetMarked, profile, gameTime);
			case TheQueenOfHatred.PHASE_THREE -> selectPhaseThreeSkill(level, queen, target, distance, profile, gameTime);
			default -> selectPhaseOneSkill(level, queen, target, distance, targetMarked, profile, gameTime);
		};
	}

	private boolean selectPhaseOneSkill(ServerLevel level, TheQueenOfHatred queen, LivingEntity target,
	                                    double distance, boolean targetMarked, PhaseProfile profile, long gameTime) {
		List<SkillCandidate> candidates = new ArrayList<>();
		int meleeEnemies = countEnemiesInRadius(level, queen, MELEE_RANGE);
		int pullEnemies = countEnemiesInRadius(level, queen, ConvergentSkill.PULL_RADIUS);

		if (distance <= MELEE_RANGE + 1.0) {
			if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.BLINK.get())) {
				Vec3 retreatPos = queen.position().add(queen.position().subtract(target.position())
						.multiply(1.0, 0.0, 1.0).normalize().scale(8.0));
				candidates.add(new SkillCandidate(36, () -> EntitySkillUtil.cast(queen,
						new EntitySkillCastRequest<>(TheQueenOfHatredSkills.BLINK.get(), null, retreatPos)).started(), null));
			}
			if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.REPEL.get())) {
				candidates.add(new SkillCandidate(28, () -> EntitySkillUtil.cast(queen,
						TheQueenOfHatredSkills.REPEL.get()).started(), CalloutEvent.PHASE_ONE_SPELL));
			}
			if (!EntitySkillUtil.isOnCooldown(queen, TheQueenOfHatredSkills.SWEEP.get())) {
				candidates.add(new SkillCandidate(24, () -> EntitySkillUtil.cast(queen,
						new EntitySkillCastRequest<>(TheQueenOfHatredSkills.SWEEP.get(), target, null)).started(), null));
			}
			if (meleeEnemies >= SPIN_DEFENSE_TARGET_COUNT
					&& !EntitySkillUtil.isOnCooldown(queen, TheQueenOfHatredSkills.SPIN.get())) {
				candidates.add(new SkillCandidate(20, () -> EntitySkillUtil.cast(queen,
						TheQueenOfHatredSkills.SPIN.get()).started(), null));
			}
			if (distance <= MELEE_RANGE && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.ATTACK.get())) {
				candidates.add(new SkillCandidate(14, () -> EntitySkillUtil.cast(queen,
						new EntitySkillCastRequest<>(TheQueenOfHatredSkills.ATTACK.get(), target, null)).started(), null));
			}
		}

		if (pullEnemies >= CONVERGENT_PHASE_ONE_TARGET_COUNT
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.CONVERGENT.get())) {
			candidates.add(new SkillCandidate(26, () -> EntitySkillUtil.cast(queen,
					TheQueenOfHatredSkills.CONVERGENT.get()).started(), CalloutEvent.PHASE_ONE_SPELL));
		}
		if (distance <= StarBeamSkill.RANGE && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.STAR_BEAM.get())) {
			candidates.add(new SkillCandidate(targetMarked ? 36 : 26, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.STAR_BEAM.get(), target, null)).started(),
					CalloutEvent.PHASE_ONE_SPELL));
		}
		if (distance <= RefractionSkill.range() && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.REFRACTION.get())) {
			candidates.add(new SkillCandidate(26, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.REFRACTION.get(), target, null)).started(), null));
		}
		if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.PILLAR_OF_LIGHT.get())) {
			candidates.add(new SkillCandidate(targetMarked ? 32 : 22, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.PILLAR_OF_LIGHT.get(), target, null)).started(),
					CalloutEvent.PHASE_ONE_SPELL));
		}
		if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.STARFALL.get())) {
			candidates.add(new SkillCandidate(20, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.STARFALL.get(), target, null)).started(),
					CalloutEvent.PHASE_ONE_SPELL));
		}
		if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.SLOWNESS.get())) {
			candidates.add(new SkillCandidate(18, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.SLOWNESS.get(), target, null)).started(), null));
		}
		if (distance > MELEE_RANGE && distance <= 12.0
				&& !EntitySkillUtil.isOnCooldown(queen, TheQueenOfHatredSkills.SWEEP.get())) {
			candidates.add(new SkillCandidate(14, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.SWEEP.get(), target, null)).started(), null));
		}

		return pickAndCast(queen, target, candidates, profile, gameTime);
	}

	private boolean selectPhaseTwoSkill(ServerLevel level, TheQueenOfHatred queen, LivingEntity target,
	                                    double distance, boolean targetMarked, PhaseProfile profile, long gameTime) {
		List<SkillCandidate> candidates = new ArrayList<>();
		int meleeEnemies = countEnemiesInRadius(level, queen, MELEE_RANGE);
		int pullEnemies = countEnemiesInRadius(level, queen, ConvergentSkill.PULL_RADIUS);

		if (pullEnemies >= CONVERGENT_PHASE_TWO_TARGET_COUNT
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.CONVERGENT.get())) {
			candidates.add(new SkillCandidate(34, () -> EntitySkillUtil.cast(queen,
					TheQueenOfHatredSkills.CONVERGENT.get()).started(), CalloutEvent.PHASE_TWO_ATTACK));
		}
		if (distance > MELEE_RANGE && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.DASH.get())) {
			candidates.add(new SkillCandidate(targetMarked ? 42 : 34, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.DASH.get(), target, null)).started(),
					CalloutEvent.PHASE_TWO_ATTACK));
		}
		if (distance <= MELEE_RANGE) {
			if (!EntitySkillUtil.isOnCooldown(queen, TheQueenOfHatredSkills.SPIN.get())) {
				candidates.add(new SkillCandidate(meleeEnemies >= SPIN_DEFENSE_TARGET_COUNT ? 40 : 28,
						() -> EntitySkillUtil.cast(queen, TheQueenOfHatredSkills.SPIN.get()).started(),
						CalloutEvent.PHASE_TWO_ATTACK));
			}
			if (!EntitySkillUtil.isOnCooldown(queen, TheQueenOfHatredSkills.SWEEP.get())) {
				candidates.add(new SkillCandidate(32, () -> EntitySkillUtil.cast(queen,
						new EntitySkillCastRequest<>(TheQueenOfHatredSkills.SWEEP.get(), target, null)).started(), null));
			}
			if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.ATTACK.get())) {
				candidates.add(new SkillCandidate(26, () -> EntitySkillUtil.cast(queen,
						new EntitySkillCastRequest<>(TheQueenOfHatredSkills.ATTACK.get(), target, null)).started(), null));
			}
			if (meleeEnemies >= SPIN_DEFENSE_TARGET_COUNT
					&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.REPEL.get())) {
				candidates.add(new SkillCandidate(22, () -> EntitySkillUtil.cast(queen,
						TheQueenOfHatredSkills.REPEL.get()).started(), CalloutEvent.PHASE_TWO_ATTACK));
			}
		}
		if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.PILLAR_OF_LIGHT.get())) {
			candidates.add(new SkillCandidate(26, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.PILLAR_OF_LIGHT.get(), target, null)).started(), null));
		}
		if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.STARFALL.get())) {
			candidates.add(new SkillCandidate(24, () -> {
				hoverAssistEndGameTime = Math.max(hoverAssistEndGameTime, gameTime + 45L);
				return EntitySkillUtil.cast(queen,
						new EntitySkillCastRequest<>(TheQueenOfHatredSkills.STARFALL.get(), target, null)).started();
			}, CalloutEvent.PHASE_TWO_ATTACK));
		}
		if (distance <= StarBeamSkill.RANGE && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.STAR_BEAM.get())) {
			candidates.add(new SkillCandidate(22, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.STAR_BEAM.get(), target, null)).started(), null));
		}
		if (distance <= RefractionSkill.range() && EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.REFRACTION.get())) {
			candidates.add(new SkillCandidate(16, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.REFRACTION.get(), target, null)).started(), null));
		}
		if (EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.SLOWNESS.get())) {
			candidates.add(new SkillCandidate(14, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.SLOWNESS.get(), target, null)).started(), null));
		}

		return pickAndCast(queen, target, candidates, profile, gameTime);
	}

	/// 三阶段蛇形怪物专属技能调度：纯地面高压追猎，禁用防御与优雅拉扯。
	private boolean selectPhaseThreeSkill(ServerLevel level, TheQueenOfHatred queen, LivingEntity target,
	                                      double distance, PhaseProfile profile, long gameTime) {
		List<SkillCandidate> candidates = new ArrayList<>();
		int nearbyEnemies = countEnemiesInRadius(level, queen, TailWhipSkill.RADIUS);

		if (distance <= MonsterBiteSkill.RANGE
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.MONSTER_BITE.get())) {
			candidates.add(new SkillCandidate(42, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.MONSTER_BITE.get(), target, null)).started(), null));
		}
		if (distance <= TailWhipSkill.RADIUS
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.TAIL_WHIP.get())) {
			candidates.add(new SkillCandidate(nearbyEnemies >= 2 ? 48 : 30, () -> EntitySkillUtil.cast(queen,
					TheQueenOfHatredSkills.TAIL_WHIP.get()).started(), CalloutEvent.PHASE_THREE_WHISPER));
		}
		if (distance >= HatredChargeSkill.MINIMUM_RANGE && distance <= HatredChargeSkill.MAXIMUM_RANGE
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.HATRED_CHARGE.get())) {
			candidates.add(new SkillCandidate(44, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.HATRED_CHARGE.get(), target, null)).started(),
					CalloutEvent.PHASE_THREE_WHISPER));
		}
		if (distance <= CataclysmBeamSkill.RANGE
				&& EntitySkillUtil.canCast(queen, TheQueenOfHatredSkills.CATACLYSM_BEAM.get())) {
			candidates.add(new SkillCandidate(distance > TailWhipSkill.RADIUS ? 38 : 22, () -> EntitySkillUtil.cast(queen,
					new EntitySkillCastRequest<>(TheQueenOfHatredSkills.CATACLYSM_BEAM.get(), target, null)).started(),
					CalloutEvent.PHASE_THREE_WHISPER));
		}

		return pickAndCast(queen, target, candidates, profile, gameTime);
	}

	private boolean pickAndCast(TheQueenOfHatred queen, LivingEntity target, List<SkillCandidate> candidates,
	                            PhaseProfile profile, long gameTime) {
		if (candidates.isEmpty()) {
			return false;
		}
		int totalWeight = 0;
		for (SkillCandidate candidate : candidates) {
			totalWeight += candidate.weight;
		}
		int roll = queen.getRandom().nextInt(totalWeight);
		for (SkillCandidate candidate : candidates) {
			roll -= candidate.weight;
			if (roll < 0) {
				boolean started = candidate.action.get();
				if (started) {
					if (candidate.callout != null && queen.getRandom().nextFloat() < 0.85F) {
						callouts.emit(queen, candidate.callout, target, false);
					}
					onOffensiveSkillCast(queen, profile, gameTime);
				}
				return started;
			}
		}
		return false;
	}

	private void onOffensiveSkillCast(TheQueenOfHatred queen, PhaseProfile profile, long gameTime) {
		if (profile.burstBeforeBreather <= 0) {
			return;
		}
		phaseTwoBurstCount++;
		if (phaseTwoBurstCount >= profile.burstBeforeBreather) {
			phaseTwoBurstCount = 0;
			breatherEndGameTime = gameTime + profile.breatherTicks;
			queen.playServerActionAnimation(TheQueenOfHatredAnim.REST);
			LivingEntity target = queen.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
			callouts.emit(queen, CalloutEvent.PHASE_TWO_BREATHER, target, false);
		}
	}

	private static int countEnemiesInRadius(ServerLevel level, TheQueenOfHatred queen, double radius) {
		double radiusSqr = radius * radius;
		return level.getEntitiesOfClass(LivingEntity.class, queen.getBoundingBox().inflate(radius),
				candidate -> candidate.isAlive() && queen.isHatedTarget(candidate)
						&& queen.hasLineOfSight(candidate) && queen.distanceToSqr(candidate) <= radiusSqr).size();
	}

	private static boolean isPathStuck(TheQueenOfHatred queen, long gameTime, long thresholdTicks) {
		return queen.getBrain().getMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
				.map(since -> gameTime - since >= thresholdTicks)
				.orElse(false);
	}

	@Nullable
	private static Vec3 teleportDestination(TheQueenOfHatred queen, LivingEntity target) {
		Vec3 offset = queen.position().subtract(target.position()).multiply(1.0, 0.0, 1.0).normalize();
		if (offset.lengthSqr() == 0.0) {
			offset = Vec3.directionFromRotation(0.0F, queen.getYRot());
		}
		for (int direction = 0; direction < TELEPORT_DESTINATION_DIRECTIONS; direction++) {
			Vec3 horizontal = offset.yRot((float) (direction * Math.TAU / TELEPORT_DESTINATION_DIRECTIONS))
					.scale(TELEPORT_TARGET_OFFSET);
			for (int height = -TELEPORT_VERTICAL_SEARCH_DISTANCE; height <= TELEPORT_VERTICAL_SEARCH_DISTANCE; height++) {
				Vec3 destination = target.position().add(horizontal).add(0.0, height, 0.0);
				if (TeleportSkill.isSafeDestination(queen, destination)) {
					return destination;
				}
			}
		}
		return null;
	}

	private static OneShot<TheQueenOfHatred> walkToRandomDestination() {
		return BehaviorBuilder.create(instance -> instance.group(
				instance.absent(MemoryModuleType.WALK_TARGET)
		).apply(instance, walkTarget -> (_, queen, _) -> {
			if (queen.isSittingOrFadingOut() || queen.ai().isApproachingSittingEdge()
					|| queen.ai().idleAnimationEndGameTime != 0 || !queen.ai().canStartIdleStroll(queen)) {
				return false;
			}

			Vec3 destination = null;
			for (int attempt = 0; attempt < IDLE_STROLL_DESTINATION_ATTEMPTS; attempt++) {
				Vec3 candidate = LandRandomPos.getPos(
						queen, MAXIMUM_IDLE_STROLL_DISTANCE, IDLE_STROLL_VERTICAL_DISTANCE);
				if (candidate == null) {
					continue;
				}

				double distanceSquared = queen.position().subtract(candidate).horizontalDistanceSqr();
				if (distanceSquared >= MINIMUM_IDLE_STROLL_DISTANCE_SQUARED
						&& distanceSquared <= MAXIMUM_IDLE_STROLL_DISTANCE_SQUARED) {
					destination = candidate;
					break;
				}
			}

			if (destination == null) {
				return false;
			}

			float speed = switch (queen.getPhase()) {
				case TheQueenOfHatred.PHASE_TWO -> RESTLESS_STROLL_SPEED;
				case TheQueenOfHatred.PHASE_THREE -> MONSTER_PROWL_SPEED;
				default -> IDLE_STROLL_SPEED;
			};
			walkTarget.set(new WalkTarget(destination, speed, 0));
			queen.ai().delayNextIdleStroll(queen);
			return true;
		}));
	}

	private static OneShot<TheQueenOfHatred> lookAtRandomLivingEntity() {
		return BehaviorBuilder.create(instance -> instance.group(
				instance.absent(MemoryModuleType.LOOK_TARGET),
				instance.present(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
		).apply(instance, (lookTarget, nearestEntities) -> (_, queen, _) -> {
			List<LivingEntity> candidates = instance.get(nearestEntities)
					.find(candidate -> candidate != queen && candidate.isAlive())
					.toList();
			if (candidates.isEmpty()) {
				return false;
			}

			LivingEntity target = candidates.get(queen.getRandom().nextInt(candidates.size()));
			int duration = Mth.nextInt(queen.getRandom(), MINIMUM_IDLE_LOOK_TICKS, MAXIMUM_IDLE_LOOK_TICKS);
			lookTarget.setWithExpiry(new EntityTracker(target, true), duration);
			return true;
		}));
	}

	private static OneShot<TheQueenOfHatred> lookInRandomDirection() {
		return BehaviorBuilder.create(instance -> instance.group(
				instance.absent(MemoryModuleType.LOOK_TARGET)
		).apply(instance, lookTarget -> (_, queen, _) -> {
			float pitch = Mth.nextFloat(queen.getRandom(),
					RANDOM_LOOK_MINIMUM_PITCH, RANDOM_LOOK_MAXIMUM_PITCH);
			float yaw = Mth.wrapDegrees(queen.getYRot()
					+ Mth.nextFloat(queen.getRandom(), -RANDOM_LOOK_MAXIMUM_YAW, RANDOM_LOOK_MAXIMUM_YAW));
			Vec3 direction = Vec3.directionFromRotation(pitch, yaw);
			int duration = Mth.nextInt(queen.getRandom(), MINIMUM_IDLE_LOOK_TICKS, MAXIMUM_IDLE_LOOK_TICKS);
			lookTarget.setWithExpiry(new BlockPosTracker(queen.getEyePosition().add(direction)), duration);
			return true;
		}));
	}

	void onHurtBy(TheQueenOfHatred queen, LivingEntity attacker) {
		queen.cancelConductorSitting();
		queen.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, attacker);
		queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
	}

	void onPhaseChanged(TheQueenOfHatred queen, ServerLevel level, int newPhase) {
		cancelSitting(queen);
		breatherEndGameTime = 0L;
		phaseTwoBurstCount = 0;
		combatStartGameTime = level.getGameTime();
		nextSkillDecisionGameTime = level.getGameTime() + 10L;
		LivingEntity target = queen.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);

		if (newPhase == TheQueenOfHatred.PHASE_TWO) {
			pendingPhaseTwoEntryBurst = true;
			callouts.emit(queen, CalloutEvent.PHASE_TWO_TRANSITION, target, true);
		} else if (newPhase == TheQueenOfHatred.PHASE_THREE) {
			pendingPhaseTwoEntryBurst = false;
			hoverAssistEndGameTime = 0L;
			queen.setHovering(false);
			callouts.emit(queen, CalloutEvent.PHASE_THREE_TRANSITION, target, true);
		}
	}

	void onRemoved(TheQueenOfHatred queen) {
		callouts.clear();
	}

	public TheQueenOfHatredCallouts callouts() {
		return callouts;
	}

	private boolean canStartIdleStroll(TheQueenOfHatred queen) {
		return queen.level().getGameTime() >= nextIdleStrollGameTime;
	}

	private void delayNextIdleStroll(TheQueenOfHatred queen) {
		int interval = queen.isPhaseTwo() ? RESTLESS_STROLL_INTERVAL_TICKS : IDLE_STROLL_INTERVAL_TICKS;
		nextIdleStrollGameTime = queen.level().getGameTime() + interval;
	}

	private long nextIdleActionGameTime() {
		return nextIdleActionGameTime;
	}

	private void scheduleNextIdleAction(TheQueenOfHatred queen, int delayTicks) {
		nextIdleActionGameTime = queen.level().getGameTime() + delayTicks;
	}

	private SittingGround getSittingGround(TheQueenOfHatred queen) {
		if (!queen.onGround() || queen.isOnFire()) {
			return SittingGround.UNSAFE;
		}
		return getSittingGround(queen, queen.getBoundingBox());
	}

	private SittingGround getSittingGround(TheQueenOfHatred queen, AABB bounds) {
		int minX = Mth.floor(bounds.minX + GROUND_CHECK_EPSILON);
		int maxX = Mth.floor(bounds.maxX - GROUND_CHECK_EPSILON);
		int minZ = Mth.floor(bounds.minZ + GROUND_CHECK_EPSILON);
		int maxZ = Mth.floor(bounds.maxZ - GROUND_CHECK_EPSILON);
		int supportY = Mth.floor(bounds.minY - GROUND_CHECK_EPSILON);
		double supportTop = Double.NaN;
		int supportedBlocks = 0;
		int unsupportedBlocks = 0;
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				var supportPos = new BlockPos(x, supportY, z);
				BlockState supportState = queen.level().getBlockState(supportPos);
				if (!supportState.getFluidState().isEmpty()
						|| supportState.is(BlockTags.FIRE)
						|| supportState.is(Blocks.LAVA)) {
					return SittingGround.UNSAFE;
				}

				VoxelShape shape = supportState.getCollisionShape(queen.level(), supportPos);
				if (!supportState.isFaceSturdy(queen.level(), supportPos, Direction.UP)) {
					if (!shape.isEmpty()) {
						return SittingGround.UNSAFE;
					}
					unsupportedBlocks++;
					continue;
				}

				double top = supportPos.getY() + shape.max(Direction.Axis.Y);
				if (Double.isNaN(supportTop)) {
					supportTop = top;
				} else if (Math.abs(supportTop - top) > GROUND_CHECK_EPSILON) {
					return SittingGround.UNSAFE;
				}
				supportedBlocks++;
			}
		}

		if (supportedBlocks == 0 || Math.abs(supportTop - bounds.minY) > GROUND_CHECK_EPSILON) {
			return SittingGround.UNSAFE;
		}

		for (BlockPos blockPos : BlockPos.betweenClosed(
				Mth.floor(bounds.minX), Mth.floor(bounds.minY), Mth.floor(bounds.minZ),
				Mth.floor(bounds.maxX - GROUND_CHECK_EPSILON),
				Mth.floor(bounds.maxY - GROUND_CHECK_EPSILON),
				Mth.floor(bounds.maxZ - GROUND_CHECK_EPSILON))) {
			BlockState state = queen.level().getBlockState(blockPos);
			if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(Blocks.LAVA)) {
				return SittingGround.UNSAFE;
			}
		}

		return unsupportedBlocks == 0 ? SittingGround.FLAT : SittingGround.EDGE;
	}

	private float getSittingEdgeFacingYaw(TheQueenOfHatred queen) {
		AABB bounds = queen.getBoundingBox();
		int minX = Mth.floor(bounds.minX + GROUND_CHECK_EPSILON);
		int maxX = Mth.floor(bounds.maxX - GROUND_CHECK_EPSILON);
		int minZ = Mth.floor(bounds.minZ + GROUND_CHECK_EPSILON);
		int maxZ = Mth.floor(bounds.maxZ - GROUND_CHECK_EPSILON);
		int supportY = Mth.floor(bounds.minY - GROUND_CHECK_EPSILON);
		double edgeDirectionX = 0.0D;
		double edgeDirectionZ = 0.0D;
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				var supportPos = new BlockPos(x, supportY, z);
				BlockState supportState = queen.level().getBlockState(supportPos);
				if (supportState.getCollisionShape(queen.level(), supportPos).isEmpty()) {
					edgeDirectionX += x + 0.5D - queen.getX();
					edgeDirectionZ += z + 0.5D - queen.getZ();
				}
			}
		}

		return edgeDirectionX == 0.0D && edgeDirectionZ == 0.0D
				? queen.getYRot()
				: Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-edgeDirectionX, edgeDirectionZ)));
	}

	void applySittingEdgeFacing(TheQueenOfHatred queen) {
		queen.applySittingEdgeFacing(sittingEdgeFacingYaw);
	}

	float sittingEdgeFacingYaw() {
		return sittingEdgeFacingYaw;
	}

	boolean sittingEdgeFacingLocked() {
		return sittingEdgeFacingLocked;
	}

	private boolean isApproachingSittingEdge() {
		return sittingEdgeApproachTarget != null;
	}

	private boolean tryApproachNearbySittingEdge(TheQueenOfHatred queen) {
		AABB bounds = queen.getBoundingBox();
		int supportY = Mth.floor(bounds.minY - GROUND_CHECK_EPSILON);
		double supportTop = bounds.minY;
		Map<BlockPos, SittingEdgeApproachTarget> edgeApproachTargets = new HashMap<>();
		for (int x = queen.blockPosition().getX() - MAXIMUM_IDLE_STROLL_DISTANCE;
		     x <= queen.blockPosition().getX() + MAXIMUM_IDLE_STROLL_DISTANCE; x++) {
			for (int z = queen.blockPosition().getZ() - MAXIMUM_IDLE_STROLL_DISTANCE;
			     z <= queen.blockPosition().getZ() + MAXIMUM_IDLE_STROLL_DISTANCE; z++) {
				double deltaX = queen.getX() - (x + 0.5D);
				double deltaZ = queen.getZ() - (z + 0.5D);
				if (deltaX * deltaX + deltaZ * deltaZ > MAXIMUM_IDLE_STROLL_DISTANCE_SQUARED) {
					continue;
				}

				var supportPos = new BlockPos(x, supportY, z);
				BlockState supportState = queen.level().getBlockState(supportPos);
				if (!supportState.isFaceSturdy(queen.level(), supportPos, Direction.UP)
						|| !supportState.getFluidState().isEmpty()
						|| supportState.is(BlockTags.FIRE)
						|| supportState.is(Blocks.LAVA)
						|| Math.abs(supportPos.getY() + supportState.getCollisionShape(queen.level(), supportPos)
						.max(Direction.Axis.Y) - supportTop) > GROUND_CHECK_EPSILON) {
					continue;
				}

				for (Direction direction : Direction.Plane.HORIZONTAL) {
					BlockPos neighborPos = supportPos.relative(direction);
					BlockState neighborState = queen.level().getBlockState(neighborPos);
					if (!neighborState.getCollisionShape(queen.level(), neighborPos).isEmpty()
							|| !neighborState.getFluidState().isEmpty()
							|| neighborState.is(BlockTags.FIRE)
							|| neighborState.is(Blocks.LAVA)) {
						continue;
					}

					double edgeX = x + 0.5D + direction.getStepX()
							* (0.5D - queen.getBbWidth() * 0.5D + SITTING_EDGE_OVERHANG);
					double edgeZ = z + 0.5D + direction.getStepZ()
							* (0.5D - queen.getBbWidth() * 0.5D + SITTING_EDGE_OVERHANG);
					AABB edgeBounds = bounds.move(edgeX - queen.getX(), 0.0D, edgeZ - queen.getZ());
					if (getSittingGround(queen, edgeBounds) != SittingGround.EDGE
							|| !queen.level().noCollision(queen, edgeBounds)) {
						continue;
					}

					BlockPos pathTarget = supportPos.above(Mth.floor(supportTop) - supportY);
					float facingYaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(
							-direction.getStepX(), direction.getStepZ())));
					edgeApproachTargets.put(pathTarget,
							new SittingEdgeApproachTarget(new Vec3(edgeX, queen.getY(), edgeZ), facingYaw));
				}
			}
		}

		if (edgeApproachTargets.isEmpty()) {
			return false;
		}

		Path path = queen.getNavigation().createPath(edgeApproachTargets.keySet(), 0);
		if (path == null || !path.canReach()) {
			return false;
		}

		sittingEdgePathTarget = path.getTarget();
		SittingEdgeApproachTarget approachTarget = edgeApproachTargets.get(sittingEdgePathTarget);
		if (approachTarget == null) {
			sittingEdgePathTarget = null;
			return false;
		}

		sittingEdgeApproachTarget = approachTarget.position;
		sittingEdgeFacingYaw = approachTarget.facingYaw;
		hasSittingEdgeFacingYaw = true;
		sittingEdgeApproachSpeedModifier = IDLE_STROLL_SPEED;
		queen.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
				new WalkTarget(sittingEdgePathTarget, IDLE_STROLL_SPEED, 0));
		return true;
	}

	private boolean tickSittingEdgeApproach(TheQueenOfHatred queen) {
		if (sittingEdgeApproachTarget == null) {
			return false;
		}

		if (!sittingEdgeApproachingDirectly) {
			if (!queen.getNavigation().isDone()) {
				return true;
			}

			Vec3 pathTargetPosition = Vec3.atBottomCenterOf(sittingEdgePathTarget);
			if (queen.position().distanceToSqr(pathTargetPosition) > 0.25D) {
				if (queen.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
					return true;
				}
				cancelSittingEdgeApproach(queen);
				return false;
			}

			queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			queen.getNavigation().stop();
			sittingEdgeApproachingDirectly = true;
		}

		if (!queen.onGround()) {
			cancelSittingEdgeApproach(queen);
			return false;
		}

		queen.getMoveControl().setWantedPosition(sittingEdgeApproachTarget.x, queen.getY(),
				sittingEdgeApproachTarget.z, sittingEdgeApproachSpeedModifier);
		return true;
	}

	private void cancelSittingEdgeApproach(TheQueenOfHatred queen) {
		if (!isApproachingSittingEdge()) {
			return;
		}

		sittingEdgePathTarget = null;
		sittingEdgeApproachTarget = null;
		sittingEdgeApproachSpeedModifier = 0.0F;
		sittingEdgeApproachingDirectly = false;
		if (!sittingEdgeFacingLocked) {
			hasSittingEdgeFacingYaw = false;
		}

		queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		queen.getNavigation().stop();
		queen.getMoveControl().setWait();
	}

	private void startSitting(TheQueenOfHatred queen, int durationTicks, boolean onEdge) {
		boolean hasApproachFacingYaw = hasSittingEdgeFacingYaw;
		float approachFacingYaw = sittingEdgeFacingYaw;
		cancelSittingEdgeApproach(queen);
		queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		queen.getNavigation().stop();
		queen.setDeltaMovement(Vec3.ZERO);
		sittingEndGameTime = queen.level().getGameTime() + durationTicks;
		if (onEdge) {
			sittingEdgeFacingYaw = hasApproachFacingYaw ? approachFacingYaw : getSittingEdgeFacingYaw(queen);
			hasSittingEdgeFacingYaw = true;
			sittingEdgeFacingLocked = true;
			queen.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
			applySittingEdgeFacing(queen);
			queen.addEntityState(TheQueenOfHatredStates.SITTING_EDGE);
		} else {
			sittingEdgeFacingLocked = false;
			hasSittingEdgeFacingYaw = false;
			queen.addEntityState(TheQueenOfHatredStates.SITTING);
		}
	}

	private boolean tickSitting(TheQueenOfHatred queen, long gameTime) {
		if (queen.isSitting() && gameTime >= sittingEndGameTime) {
			queen.addEntityState(queen.isSittingEdge()
					? TheQueenOfHatredStates.SITTING_EDGE_FADE_OUT
					: TheQueenOfHatredStates.SITTING_FADE_OUT);
			sittingFadeOutEndGameTime = gameTime + TheQueenOfHatred.SITTING_FADE_OUT_TICKS;
			return false;
		}

		if (queen.isSittingFadeOut() && gameTime >= sittingFadeOutEndGameTime) {
			queen.removeEntityState(TheQueenOfHatredStates.SITTING_FADE_OUT);
			queen.removeEntityState(TheQueenOfHatredStates.SITTING_EDGE_FADE_OUT);
			sittingEndGameTime = 0;
			sittingFadeOutEndGameTime = 0;
			sittingEdgeFacingLocked = false;
			hasSittingEdgeFacingYaw = false;
			return true;
		}

		return false;
	}

	void cancelSitting(TheQueenOfHatred queen) {
		scheduleNextIdleAction(queen, Mth.nextInt(queen.getRandom(),
				MINIMUM_IDLE_ACTION_INTERVAL_TICKS, MAXIMUM_IDLE_ACTION_INTERVAL_TICKS));
		if (idleAnimationEndGameTime != 0) {
			idleAnimationEndGameTime = 0;
			queen.stopServerActionAnimation();
		}

		cancelSittingEdgeApproach(queen);
		if (!queen.isSittingOrFadingOut()) {
			return;
		}

		queen.removeEntityState(TheQueenOfHatredStates.SITTING);
		queen.removeEntityState(TheQueenOfHatredStates.SITTING_EDGE);
		queen.removeEntityState(TheQueenOfHatredStates.SITTING_FADE_OUT);
		queen.removeEntityState(TheQueenOfHatredStates.SITTING_EDGE_FADE_OUT);
		sittingEndGameTime = 0;
		sittingFadeOutEndGameTime = 0;
		sittingEdgeFacingLocked = false;
		hasSittingEdgeFacingYaw = false;
	}

	void updateActivity(TheQueenOfHatred queen) {
		queen.getBrain().setActiveActivityToFirstValid(List.of(Activity.FIGHT, Activity.IDLE));
		boolean hasTarget = queen.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).isPresent();
		if (hasTarget) {
			cancelSitting(queen);
			cancelSittingEdgeApproach(queen);
		} else {
			onLeaveCombat(queen);
		}

		if (queen.isSittingOrFadingOut() && !queen.getNavigation().isDone()) {
			cancelSitting(queen);
		}

		if (queen.isSittingOrFadingOut()) {
			queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			queen.getNavigation().stop();
		}
	}

	void tick(TheQueenOfHatred queen) {
		callouts.tick(queen);
		long gameTime = queen.level().getGameTime();
		if (EntitySkillUtil.hasActiveSkills(queen)) {
			cancelSitting(queen);
			return;
		}

		if (!profileFor(queen).allowHumanIdle) {
			cancelSitting(queen);
			return;
		}

		if (idleAnimationEndGameTime != 0) {
			if (gameTime >= idleAnimationEndGameTime) {
				idleAnimationEndGameTime = 0;
				queen.stopServerActionAnimation();
				scheduleNextIdleAction(queen, Mth.nextInt(queen.getRandom(),
						MINIMUM_IDLE_ACTION_INTERVAL_TICKS, MAXIMUM_IDLE_ACTION_INTERVAL_TICKS));
			}
			return;
		}

		if (tickSitting(queen, gameTime)) {
			scheduleNextIdleAction(queen, Mth.nextInt(queen.getRandom(),
					MINIMUM_IDLE_ACTION_INTERVAL_TICKS, MAXIMUM_IDLE_ACTION_INTERVAL_TICKS));
			return;
		}

		if (queen.isSittingOrFadingOut()
				|| queen.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).isPresent()) {
			return;
		}

		if (isApproachingSittingEdge()) {
			if (getSittingGround(queen) == SittingGround.EDGE) {
				startSitting(queen, Mth.nextInt(queen.getRandom(),
						MINIMUM_SITTING_DURATION_TICKS, MAXIMUM_SITTING_DURATION_TICKS), true);
			} else if (!tickSittingEdgeApproach(queen)) {
				scheduleNextIdleAction(queen, Mth.nextInt(queen.getRandom(),
						MINIMUM_IDLE_ACTION_INTERVAL_TICKS, MAXIMUM_IDLE_ACTION_INTERVAL_TICKS));
			}
			return;
		}

		if (nextIdleActionGameTime() == 0) {
			scheduleNextIdleAction(queen, Mth.nextInt(queen.getRandom(),
					MINIMUM_IDLE_ACTION_INTERVAL_TICKS, MAXIMUM_IDLE_ACTION_INTERVAL_TICKS));
			return;
		}

		if (gameTime < nextIdleActionGameTime()) {
			return;
		}

		SittingGround sittingGround = getSittingGround(queen);
		if (sittingGround == SittingGround.UNSAFE) {
			scheduleNextIdleAction(queen, Mth.nextInt(queen.getRandom(),
					MINIMUM_IDLE_ACTION_INTERVAL_TICKS, MAXIMUM_IDLE_ACTION_INTERVAL_TICKS));
			return;
		}

		IdleAction[] actions = IdleAction.values();
		IdleAction action = actions[queen.getRandom().nextInt(actions.length)];
		if (action != IdleAction.SIT) {
			queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			queen.getNavigation().stop();
			queen.setDeltaMovement(Vec3.ZERO);
			queen.playServerActionAnimation(action == IdleAction.REST ? TheQueenOfHatredAnim.REST : TheQueenOfHatredAnim.TOSS);
			idleAnimationEndGameTime = gameTime + (action == IdleAction.REST ? REST_DURATION_TICKS : TOSS_DURATION_TICKS);
			return;
		}

		if (sittingGround == SittingGround.EDGE) {
			startSitting(queen, Mth.nextInt(queen.getRandom(),
					MINIMUM_SITTING_DURATION_TICKS, MAXIMUM_SITTING_DURATION_TICKS), true);
			return;
		}

		if (tryApproachNearbySittingEdge(queen)) {
			return;
		}

		startSitting(queen, Mth.nextInt(queen.getRandom(),
				MINIMUM_SITTING_DURATION_TICKS, MAXIMUM_SITTING_DURATION_TICKS), false);
	}

	private enum IdleAction {
		SIT,
		REST,
		TOSS
	}

	private enum SittingGround {
		UNSAFE,
		FLAT,
		EDGE
	}

	private static final class PhaseProfile {
		private final boolean combatHoverPrimary;
		private final boolean combatHoverAssist;
		private final double preferredMinRange;
		private final double preferredMaxRange;
		private final int minSkillGapTicks;
		private final int maxSkillGapTicks;
		private final int burstBeforeBreather;
		private final int breatherTicks;
		private final float groundChaseSpeed;
		private final double hoverSpeed;
		private final boolean allowHumanIdle;
		private final int laserCooldownThresholdTicks;

		private PhaseProfile(boolean combatHoverPrimary, boolean combatHoverAssist,
		                     double preferredMinRange, double preferredMaxRange,
		                     int minSkillGapTicks, int maxSkillGapTicks,
		                     int burstBeforeBreather, int breatherTicks,
		                     float groundChaseSpeed, double hoverSpeed,
		                     boolean allowHumanIdle, int laserCooldownThresholdTicks) {
			this.combatHoverPrimary = combatHoverPrimary;
			this.combatHoverAssist = combatHoverAssist;
			this.preferredMinRange = preferredMinRange;
			this.preferredMaxRange = preferredMaxRange;
			this.minSkillGapTicks = minSkillGapTicks;
			this.maxSkillGapTicks = maxSkillGapTicks;
			this.burstBeforeBreather = burstBeforeBreather;
			this.breatherTicks = breatherTicks;
			this.groundChaseSpeed = groundChaseSpeed;
			this.hoverSpeed = hoverSpeed;
			this.allowHumanIdle = allowHumanIdle;
			this.laserCooldownThresholdTicks = laserCooldownThresholdTicks;
		}
	}

	private static final class SkillCandidate {
		private final int weight;
		private final Supplier<Boolean> action;
		private final @Nullable CalloutEvent callout;

		private SkillCandidate(int weight, Supplier<Boolean> action, @Nullable CalloutEvent callout) {
			this.weight = weight;
			this.action = action;
			this.callout = callout;
		}
	}

	private static final class SittingEdgeApproachTarget {
		private final Vec3 position;
		private final float facingYaw;

		private SittingEdgeApproachTarget(Vec3 position, float facingYaw) {
			this.position = position;
			this.facingYaw = facingYaw;
		}
	}

	private static final class RandomStopAndWaitBehavior extends Behavior<TheQueenOfHatred> {
		private long waitEndTimestamp;

		private RandomStopAndWaitBehavior() {
			super(Map.of(MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT), MAXIMUM_IDLE_WAIT_TICKS);
		}

		@Override
		protected void start(ServerLevel level, TheQueenOfHatred queen, long timestamp) {
			queen.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			queen.getNavigation().stop();
			int duration = Mth.nextInt(queen.getRandom(), MINIMUM_IDLE_WAIT_TICKS, MAXIMUM_IDLE_WAIT_TICKS);
			waitEndTimestamp = timestamp + duration;
		}

		@Override
		protected boolean canStillUse(ServerLevel level, TheQueenOfHatred queen, long timestamp) {
			return timestamp < waitEndTimestamp;
		}
	}
}
