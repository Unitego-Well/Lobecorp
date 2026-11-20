package org.unitego.lobecorp.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.Level;
import org.joml.Matrix4dc;

/// 在提取阶段冻结本帧显示数据，返回的提交回调不再读取世界业务状态。
@FunctionalInterface
public interface ILcAnimationDisplay {
	Frame extract(Level level, float partialTick);

	@FunctionalInterface
	public interface Frame {
		public void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, int packedLight);

		/// `worldFromRender` 将当前渲染空间映射到世界；只在本次调用中读取，不跨提交保留。
		///
		/// 默认实现保留原四参回调，空间相关装饰器可覆盖此入口并继续向基础帧传递同一映射。
		public default void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera,
		                           int packedLight, Matrix4dc worldFromRender) {
			submit(poses, collector, camera, packedLight);
		}
	}
}
