package org.unitego.lobecorp.animation.definition;

import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;

/// 工厂仅创建每次播放的本地状态；资源与附着在 `onStart` 分配，在 `onStop` 释放。
/// 姿态在启动前及跳转、参数变更或循环边界均可能采样，`modifyPose` 不依赖启动资源，也不执行实际行为或累积状态。
/// 播放中修改影响采样的本地参数后，调用 [LcAnimationInstance#rebasePose()]，避免参数切换被追补为根位移。
public interface ILcAnimationBehavior {
	/// 空集合不声明覆盖；`null` 表示返回姿态包含的全部骨骼，显式集合中的缺失骨骼覆盖为单位姿态。
	default @Nullable Set<String> ownedBones() {
		return Set.of();
	}

	default LcSkeletalPose modifyPose(LcAnimationContext context, LcSkeletalPose pose) {
		return pose;
	}

	/// 按声明顺序启动；时间线跳转不会跳过后续行为的启动。
	default void onStart(LcAnimationInstance instance) {
	}

	default void onTick(LcAnimationContext context) {
	}

	/// 启动中停止或抛出异常也会进入清理；实现须容忍启动尚未完成。
	default void onStop(LcAnimationInstance instance) {
	}
}
