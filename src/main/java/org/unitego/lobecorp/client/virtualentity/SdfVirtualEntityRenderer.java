package org.unitego.lobecorp.client.virtualentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.unitego.lobecorp.api.client.render.volume.ISdfVolumeSubmitter;
import org.unitego.lobecorp.api.client.virtualentity.VirtualEntitySdfAdapter.ILocalVolumeProvider;
import org.unitego.lobecorp.api.client.virtualentity.VirtualEntitySdfAdapter.LocalVolume;
import org.unitego.lobecorp.client.animation.ILcAnimationDisplay;
import org.unitego.lobecorp.util.client.render.volume.SdfVolumeUtil;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.Objects;

public class SdfVirtualEntityRenderer<T extends VirtualEntity> implements IVirtualEntityRenderer<T> {
	private final IVirtualEntityRenderer<? super T> base;
	private final ILocalVolumeProvider<? super T> provider;
	private final ISdfVolumeSubmitter submitter;

	public SdfVirtualEntityRenderer(IVirtualEntityRenderer<? super T> base,
	                                ILocalVolumeProvider<? super T> provider, ISdfVolumeSubmitter submitter) {
		this.base = Objects.requireNonNull(base);
		this.provider = Objects.requireNonNull(provider);
		this.submitter = Objects.requireNonNull(submitter);
	}

	@Override
	public ILcAnimationDisplay.Frame extract(T entity, float partialTick) {
		var display = Objects.requireNonNull(base.extract(entity, partialTick));
		var volume = Objects.requireNonNull(provider.extract(entity, partialTick));
		return volume.isEmpty() ? display : new Frame(display, volume.orElseThrow(), submitter);
	}

	@Override
	public void onEvent(Level level, long runtimeId, Vec3 position, int event) {
		base.onEvent(level, runtimeId, position, event);
	}

	private static class Frame implements ILcAnimationDisplay.Frame {
		private final ILcAnimationDisplay.Frame display;
		private final LocalVolume volume;
		private final ISdfVolumeSubmitter submitter;

		private Frame(ILcAnimationDisplay.Frame display, LocalVolume volume, ISdfVolumeSubmitter submitter) {
			this.display = display;
			this.volume = volume;
			this.submitter = submitter;
		}

		/// 旧入口缺少渲染到世界的映射，只保留模型，不推测切割体的世界位置。
		@Override
		public void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, int packedLight) {
			display.submit(poses, collector, camera, packedLight);
		}

		@Override
		public void submit(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, int packedLight,
		                   Matrix4dc worldFromRender) {
			var local = volume.localPlacement();
			var anchor = local.anchor();
			var world = new Matrix4d(worldFromRender)
					.mul(new Matrix4d(poses.last().pose()))
					.translate(anchor.x, anchor.y, anchor.z)
					.rotate(local.rotation())
					.scale(local.scale());
			var placement = SdfVolumeUtil.tryFromMatrix(world);
			display.submit(poses, collector, camera, packedLight, worldFromRender);
			placement.ifPresent(value -> submitter.submit(volume.program(), value));
		}
	}
}