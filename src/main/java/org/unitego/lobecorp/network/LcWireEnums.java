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
import org.unitego.lobecorp.network.tc.EntitySkillSyncPayload.Callback;
import org.unitego.lobecorp.network.tc.ItemOperationResultPayload.Result;
import org.unitego.lobecorp.util.serialization.EnumStreamCodecUtil.Mapping;
import org.unitego.lobecorp.world.containment.WorkType;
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
	public static final Mapping<ItemOperation> ITEM_OPERATION = new Mapping<>(ItemOperation.class,
			List.of(ItemOperation.ATTACK, ItemOperation.USE));
	public static final Mapping<ItemOperationPhase> ITEM_PHASE = new Mapping<>(ItemOperationPhase.class,
			List.of(ItemOperationPhase.PRESS, ItemOperationPhase.SHORT_PRESS, ItemOperationPhase.LONG_PRESS,
					ItemOperationPhase.REPEAT, ItemOperationPhase.RELEASE, ItemOperationPhase.CANCEL, ItemOperationPhase.KEEP_ALIVE));
	public static final Mapping<Result> ITEM_RESULT = new Mapping<>(Result.class,
			List.of(Result.RECEIVED, Result.ACCEPTED, Result.WAITING, Result.REJECTED, Result.INVALIDATED));
	public static final Mapping<WorkType> WORK = new Mapping<>(WorkType.class,
			List.of(WorkType.INSTINCT, WorkType.INSIGHT, WorkType.ATTACHMENT, WorkType.REPRESSION));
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
