package org.unitego.lobecorp.network;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import org.unitego.lobecorp.animation.LcControllerBlendType;
import org.unitego.lobecorp.animation.LcRotationTransitionMode;
import org.unitego.lobecorp.animation.LcTransitionMode;
import org.unitego.lobecorp.animation.behavior.LcRootMotion.Axis;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy.Channel;
import org.unitego.lobecorp.attachment.LcAnchorReference;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.network.tc.ConductorEntityDataSyncPayload.ChangeType;
import org.unitego.lobecorp.network.tc.ConductorEntityDataSyncPayload.UnitField;
import org.unitego.lobecorp.network.tc.EntitySkillSyncPayload.Callback;
import org.unitego.lobecorp.network.tc.ItemOperationResultPayload.Result;
import org.unitego.lobecorp.network.tc.WarpAnchorRiftPayload.Phase;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Tab;
import org.unitego.lobecorp.network.ts.ConductorCommandPayload.Action;
import org.unitego.lobecorp.network.ts.ConductorCommandPayload.TargetSelection;
import org.unitego.lobecorp.util.serialization.EnumStreamCodecUtil.Mapping;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime.SkillState;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxShapeType;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHostReference;

import java.util.List;

public class LcWireEnums {
	public static final Mapping<InteractionHand> HAND = new Mapping<>(InteractionHand.class,
			List.of(InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND));
	public static final Mapping<HumanoidArm> ARM = new Mapping<>(HumanoidArm.class,
			List.of(HumanoidArm.LEFT, HumanoidArm.RIGHT));
	public static final Mapping<ItemDisplayContext> ITEM_DISPLAY = new Mapping<>(ItemDisplayContext.class,
			List.of(ItemDisplayContext.NONE, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
					ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
					ItemDisplayContext.HEAD, ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED,
					ItemDisplayContext.ON_SHELF));
	public static final Mapping<Action> CONDUCTOR_ACTION = new Mapping<>(Action.class,
			List.of(Action.SNAPSHOT, Action.CREATE_TEAM, Action.ASSIGN, Action.RELEASE, Action.SET_MODE, Action.MOVE,
					Action.ATTACK, Action.HOSTILITY, Action.FORCE_LOAD, Action.CAST, Action.SET_COLOR, Action.SET_ATTACK_MODE,
					Action.STOP, Action.ATTACK_POINT, Action.SET_COMBAT_BEHAVIOR, Action.AIM, Action.END_MANUAL_CONTROL));
	public static final Mapping<TargetSelection> TARGET_SELECTION = new Mapping<>(TargetSelection.class,
			List.of(TargetSelection.NONE, TargetSelection.ENTITY, TargetSelection.POSITION));
	public static final Mapping<ChangeType> CONDUCTOR_CHANGE = new Mapping<>(ChangeType.class,
			List.of(ChangeType.FULL, ChangeType.UNIT, ChangeType.REMOVE_UNIT, ChangeType.ABILITIES));
	public static final Mapping<UnitField> CONDUCTOR_FIELD = new Mapping<>(UnitField.class,
			List.of(UnitField.TEAM, UnitField.BEHAVIOR, UnitField.ACTIVITY, UnitField.ATTACK, UnitField.ORDER, UnitField.TARGET,
					UnitField.DESTINATION, UnitField.ORIGIN, UnitField.COMMANDED_SKILL, UnitField.MOVE_RESULT, UnitField.MOVEMENT_SPEED));
	public static final Mapping<ConductorData.BehaviorState> BEHAVIOR_STATE = new Mapping<>(ConductorData.BehaviorState.class,
			List.of(ConductorData.BehaviorState.PATROL, ConductorData.BehaviorState.IDLE, ConductorData.BehaviorState.GUARD,
					ConductorData.BehaviorState.STANDBY));
	public static final Mapping<ConductorData.CombatBehavior> COMBAT_BEHAVIOR = new Mapping<>(ConductorData.CombatBehavior.class,
			List.of(ConductorData.CombatBehavior.ACTIVE, ConductorData.CombatBehavior.PASSIVE, ConductorData.CombatBehavior.NEUTRAL));
	public static final Mapping<ConductorData.FormationMode> FORMATION = new Mapping<>(ConductorData.FormationMode.class,
			List.of(ConductorData.FormationMode.SCATTERED, ConductorData.FormationMode.FORMATION, ConductorData.FormationMode.UNIFORM));
	public static final Mapping<ConductorData.AttackState> ATTACK_STATE = new Mapping<>(ConductorData.AttackState.class,
			List.of(ConductorData.AttackState.AUTO, ConductorData.AttackState.MANUAL));
	public static final Mapping<ConductorData.OrderType> ORDER = new Mapping<>(ConductorData.OrderType.class,
			List.of(ConductorData.OrderType.NONE, ConductorData.OrderType.MOVE, ConductorData.OrderType.ATTACK,
					ConductorData.OrderType.ATTACK_POINT, ConductorData.OrderType.RETURN, ConductorData.OrderType.CLEANUP,
					ConductorData.OrderType.REASSEMBLE));
	public static final Mapping<ConductorData.MoveResult> MOVE_RESULT = new Mapping<>(ConductorData.MoveResult.class,
			List.of(ConductorData.MoveResult.NONE, ConductorData.MoveResult.ARRIVED, ConductorData.MoveResult.UNREACHABLE,
					ConductorData.MoveResult.CANCELED));
	public static final Mapping<ItemOperation> ITEM_OPERATION = new Mapping<>(ItemOperation.class,
			List.of(ItemOperation.ATTACK, ItemOperation.USE));
	public static final Mapping<ItemOperationPhase> ITEM_PHASE = new Mapping<>(ItemOperationPhase.class,
			List.of(ItemOperationPhase.PRESS, ItemOperationPhase.SHORT_PRESS, ItemOperationPhase.LONG_PRESS,
					ItemOperationPhase.REPEAT, ItemOperationPhase.RELEASE, ItemOperationPhase.CANCEL, ItemOperationPhase.KEEP_ALIVE));
	public static final Mapping<Result> ITEM_RESULT = new Mapping<>(Result.class,
			List.of(Result.RECEIVED, Result.ACCEPTED, Result.WAITING, Result.REJECTED, Result.INVALIDATED));
	public static final Mapping<WorkType> WORK = new Mapping<>(WorkType.class,
			List.of(WorkType.INSTINCT, WorkType.INSIGHT, WorkType.ATTACHMENT, WorkType.REPRESSION));
	public static final Mapping<WorkSnapshot.Phase> WORK_PHASE = new Mapping<>(WorkSnapshot.Phase.class,
			List.of(WorkSnapshot.Phase.QUEUED, WorkSnapshot.Phase.ACTIVE, WorkSnapshot.Phase.COMPLETED, WorkSnapshot.Phase.LEFT,
					WorkSnapshot.Phase.CANCELLED, WorkSnapshot.Phase.DIED, WorkSnapshot.Phase.SHIFT_ENDED));
	public static final Mapping<FacilityStations.Kind> STATION = new Mapping<>(FacilityStations.Kind.class,
			List.of(FacilityStations.Kind.TERMINAL, FacilityStations.Kind.CONTROL_CONSOLE, FacilityStations.Kind.RESEARCH_BENCH,
					FacilityStations.Kind.SPECIAL_ARCHIVE));
	public static final Mapping<Tab> STATION_TAB = new Mapping<>(Tab.class, List.of(Tab.OVERVIEW, Tab.EXTRACTION));
	public static final Mapping<Phase> RIFT_PHASE = new Mapping<>(Phase.class, List.of(Phase.OPEN, Phase.CANCEL, Phase.TRANSFER));
	public static final Mapping<HitboxPurpose> HITBOX_PURPOSE = new Mapping<>(HitboxPurpose.class,
			List.of(HitboxPurpose.DAMAGE, HitboxPurpose.DETECTION, HitboxPurpose.MELEE));
	public static final Mapping<HitboxShapeType> HITBOX_SHAPE = new Mapping<>(HitboxShapeType.class,
			List.of(HitboxShapeType.SPHERE, HitboxShapeType.CYLINDER, HitboxShapeType.BOX, HitboxShapeType.SECTOR_CYLINDER,
					HitboxShapeType.CONE, HitboxShapeType.ELLIPSOID, HitboxShapeType.RING_CYLINDER, HitboxShapeType.BOX_RING_CYLINDER));
	public static final Mapping<Callback> SKILL_CALLBACK = new Mapping<>(Callback.class,
			List.of(Callback.WINDUP_START, Callback.ACTIVATE, Callback.END, Callback.RECOVERY_END, Callback.CANCEL,
					Callback.ENTER_RECOVERY, Callback.SNAPSHOT));
	public static final Mapping<SkillState> SKILL_STATE = new Mapping<>(SkillState.class,
			List.of(SkillState.WINDUP, SkillState.ACTIVE, SkillState.RECOVERY));
	public static final Mapping<IVirtualEntityHostReference.Kind> VIRTUAL_HOST = new Mapping<>(IVirtualEntityHostReference.Kind.class,
			List.of(IVirtualEntityHostReference.Kind.LEVEL, IVirtualEntityHostReference.Kind.CHUNK, IVirtualEntityHostReference.Kind.BLOCK,
					IVirtualEntityHostReference.Kind.ENTITY, IVirtualEntityHostReference.Kind.PARENT));
	public static final Mapping<LcAnchorReference.Kind> ANCHOR = new Mapping<>(LcAnchorReference.Kind.class,
			List.of(LcAnchorReference.Kind.WORLD, LcAnchorReference.Kind.ENTITY, LcAnchorReference.Kind.ANIMATION));
	public static final Mapping<LcAnimationTermination> TERMINATION = new Mapping<>(LcAnimationTermination.class,
			List.of(LcAnimationTermination.NONE, LcAnimationTermination.FINISHED, LcAnimationTermination.STOPPED,
					LcAnimationTermination.UNAVAILABLE, LcAnimationTermination.UNTRACKED, LcAnimationTermination.WORLD_CLEAR));
	public static final Mapping<Axis> ROOT_AXIS = new Mapping<>(Axis.class, List.of(Axis.X, Axis.Y, Axis.Z));
	public static final Mapping<Channel> ANIMATION_CHANNEL = new Mapping<>(Channel.class,
			List.of(Channel.TRANSLATION, Channel.ROTATION, Channel.SCALE));
	public static final Mapping<LcTransitionMode> TRANSITION = new Mapping<>(LcTransitionMode.class,
			List.of(LcTransitionMode.OVERLAP, LcTransitionMode.SEQUENTIAL));
	public static final Mapping<LcRotationTransitionMode> ROTATION = new Mapping<>(LcRotationTransitionMode.class,
			List.of(LcRotationTransitionMode.NORMAL, LcRotationTransitionMode.SHORTEST_PATH));
	public static final Mapping<LcControllerBlendType> BLEND = new Mapping<>(LcControllerBlendType.class,
			List.of(LcControllerBlendType.ADDITIVE, LcControllerBlendType.OVERRIDE, LcControllerBlendType.MASK));
}
