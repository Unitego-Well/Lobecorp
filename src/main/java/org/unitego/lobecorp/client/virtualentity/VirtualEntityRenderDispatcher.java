package org.unitego.lobecorp.client.virtualentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.context.ContextKey;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Matrix4f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.client.animation.ILcAnimationDisplay;
import org.unitego.lobecorp.client.animation.LcAnimationDisplays;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.attachment.LcClientAttachments;
import org.unitego.lobecorp.client.attachment.LcRenderAnchorContext;
import org.unitego.lobecorp.registry.client.virtualentity.VirtualEntityRenderers;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.ArrayList;
import java.util.List;

public interface VirtualEntityRenderDispatcher {
	ContextKey<List<Frame>> FRAMES = new ContextKey<>(Lobecorp.id("virtual_entity_frames"));
	java.util.concurrent.atomic.AtomicReference<List<Frame>> CURRENT = new java.util.concurrent.atomic.AtomicReference<>(List.of());

	static void clear() {
		CURRENT.set(List.of());
	}

	static void extract(ExtractLevelRenderStateEvent event) {
		var level = event.getLevel();
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}
		var data = VirtualEntities.data(level);
		var frames = new ArrayList<Frame>();
		float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (var entity : data.entities().values()) {
			extractEntity(entity, partial, frames);
		}
		for (var entity : data.mirrors().values()) {
			extractEntity(entity, partial, frames);
		}
		var frozen = List.copyOf(frames);
		CURRENT.set(frozen);
		event.getRenderState().setRenderData(FRAMES, frozen);
	}

	private static void extractEntity(VirtualEntity entity, float partial, List<Frame> frames) {
		if (entity.isRemoved() || (entity.animation() == null || entity.texture() == null)
				&& entity.attachments().isEmpty() && !VirtualEntityRenderers.RENDERERS.containsKey(entity.type())) {
			return;
		}
		var transform = entity.renderTransform(partial);
		var binding = entity.modelTarget() == null ? null : LcClientAttachments.extractedFrame(entity.modelTarget());
		if (entity.modelTarget() != null && binding == null) {
			var animated = LcClientAnimations.worldTransform(entity.modelTarget(), partial);
			if (animated == null) {
				return;
			}
			transform = animated;
		}
		var root = binding == null ? new Matrix4f(transform.matrix()) : new Matrix4f(binding.worldMatrix());
		var position = root.getTranslation(new org.joml.Vector3f());
		int light = LevelRenderer.getLightCoords(entity.level(), BlockPos.containing(position.x, position.y, position.z));
		frames.add(new Frame(root, VirtualEntityRenderers.renderer(entity).extract(entity, partial), light, binding, new Matrix4f()));
		for (var attachment : entity.attachments()) {
			var offset = new Matrix4f(attachment.offset().matrix());
			var matrix = new Matrix4f(root).mul(offset);
			frames.add(new Frame(matrix, LcAnimationDisplays.modelFrame(attachment.animation(), attachment.texture(),
					entity.level(), partial), light, binding, offset));
		}
	}

	static void submit(SubmitCustomGeometryEvent event) {
		var frames = event.getLevelRenderState().getRenderData(FRAMES);
		if (frames == null) {
			return;
		}
		var camera = event.getLevelRenderState().cameraRenderState;
		for (var frame : frames) {
			if (frame.binding != null && frame.binding.snapshot().renderAnchor() != null) {
				continue;
			}
			var poses = event.getPoseStack();
			poses.pushPose();
			try {
				poses.translate(-camera.pos.x, -camera.pos.y, -camera.pos.z);
				var matrix = frame.binding == null ? frame.matrix : LcClientAttachments.worldMatrix(frame.binding);
				if (matrix != null) {
					poses.mulPose(frame.binding == null ? matrix : new Matrix4f(matrix).mul(frame.offset));
				} else {
					continue;
				}
				frame.display.submit(poses, event.getSubmitNodeCollector(), camera, frame.light);
			} finally {
				poses.popPose();
			}
		}
	}

	static void submitAnchors(LcRenderAnchorContext context, SubmitNodeCollector collector,
	                          CameraRenderState camera, int light) {
		for (var frame : CURRENT.get()) {
			if (frame.binding == null) {
				continue;
			}
			var matrix = LcClientAttachments.renderMatrix(frame.binding, context);
			if (matrix != null) {
				var poses = new PoseStack();
				poses.mulPose(matrix.mul(frame.offset));
				frame.display.submit(poses, collector, camera, light);
			}
		}
	}

	record Frame(Matrix4f matrix, ILcAnimationDisplay.Frame display, int light,
	             LcClientAttachments.Frame binding, Matrix4f offset) {
	}
}
