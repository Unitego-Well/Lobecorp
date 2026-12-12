package org.unitego.lobecorp.api.client.virtualentity;

import org.unitego.lobecorp.api.client.render.volume.ISdfVolumeSubmitter;
import org.unitego.lobecorp.api.client.render.volume.SdfPlacement;
import org.unitego.lobecorp.api.client.render.volume.SdfProgram;
import org.unitego.lobecorp.client.virtualentity.SdfVirtualEntityRenderer;
import org.unitego.lobecorp.client.virtualentity.IVirtualEntityRenderer;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.Objects;
import java.util.Optional;

/// 可选的虚拟实体渲染适配入口；两侧核心不保存对方的状态或生命周期。
public class VirtualEntitySdfAdapter {
	/// 包装后仍由原注册所有者登记一次，保留基础模型与实时事件处理。
	public static <T extends VirtualEntity> IVirtualEntityRenderer<T> decorate(
			IVirtualEntityRenderer<? super T> base, ILocalVolumeProvider<? super T> provider,
			ISdfVolumeSubmitter submitter) {
		return new SdfVirtualEntityRenderer<>(base, provider, submitter);
	}

	/// 仅在提取阶段读取本地对象或已有同步镜像；返回值必须冻结本次提交所需数据。
	@FunctionalInterface
	public interface ILocalVolumeProvider<T extends VirtualEntity> {
		public Optional<LocalVolume> extract(T entity, float partialTick);
	}

	/// 位姿相对虚拟实体的最终渲染根；父链、宿主锚点和绑定偏移由现有提交路径提供。
	public record LocalVolume(SdfProgram program, SdfPlacement localPlacement) {
		public LocalVolume(SdfProgram program) {
			this(program, SdfPlacement.identity());
		}

		public LocalVolume {
			Objects.requireNonNull(program);
			Objects.requireNonNull(localPlacement);
		}
	}
}