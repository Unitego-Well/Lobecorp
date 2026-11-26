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
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.client.animation.ILcAnimationDisplay;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.attachment.LcClientAttachments;
import org.unitego.lobecorp.client.attachment.LcRenderAnchorContext;
import org.unitego.lobecorp.registry.client.virtualentity.VirtualEntityRenderers;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class VirtualEntityRenderDispatcher {
	private static final ContextKey<List<Frame>> FRAMES = new ContextKey<>(Lobecorp.id("virtual_entity_frames"));
	private static final AtomicReference<List<Frame>> CURRENT = new AtomicReference<>(List.of());

	public static void clear() {
		CURRENT.set(List.of());
	}

	public static void extract(ExtractLevelRenderStateEvent event) {
		var level = event.getLevel();
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			CURRENT.set(List.of());
			event.getRenderState().setRenderData(FRAMES, List.of());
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
		if (entity.isRemoved() || !entity.worldRendered() || !entity.host().isAvailable(entity)
				|| (entity.animation() == null || entity.texture() == null)
				&& !VirtualEntityRenderers.isRegistered(entity.type())) {
			return;
		}
		var placement = placement(entity, partial);
		if (placement == null) {
			return;
		}
		var position = placement.matrix.getTranslation(new Vector3f());
		var block = BlockPos.containing(position.x, position.y, position.z);
		if (!entity.level().hasChunkAt(block)) {
			return;
		}
		int light = LevelRenderer.getLightCoords(entity.level(), block);
		frames.add(new Frame(placement.matrix, VirtualEntityRenderers.renderer(entity).extract(entity, partial),
				light, placement.binding, placement.offset));
	}

	private static @Nullable Placement placement(VirtualEntity entity, float partial) {
		var parent = entity.host().parent();
		if (entity.localTransform() != null && parent != null) {
			var inherited = placement(parent, partial);
			if (inherited == null) {
				return null;
			}
			var offset = new Matrix4f(entity.localTransform().matrix());
			return new Placement(new Matrix4f(inherited.matrix).mul(offset), inherited.binding,
					new Matrix4f(inherited.offset).mul(offset));
		}

		var transform = entity.renderTransform(partial);
		var binding = entity.modelTarget() == null ? null : LcClientAttachments.extractedFrame(entity.modelTarget());
		if (entity.modelTarget() != null && binding == null) {
			var animated = LcClientAnimations.worldTransform(entity.modelTarget(), partial);
			if (animated == null) {
				return null;
			}
			transform = animated;
		}
		var root = binding == null ? new Matrix4f(transform.matrix()) : new Matrix4f(binding.worldMatrix());
		return new Placement(root, binding, new Matrix4f());
	}

	public static void submit(SubmitCustomGeometryEvent event) {
		var frames = event.getLevelRenderState().getRenderData(FRAMES);
		if (frames == null || frames.isEmpty()) {
			return;
		}
		var camera = event.getLevelRenderState().cameraRenderState;
		var basis = new Matrix4d(event.getPoseStack().last().pose());
		var worldFromRender = validMapping(basis) ? new Matrix4d()
				.translation(camera.pos.x, camera.pos.y, camera.pos.z)
				.mul(basis.invert()) : null;
		boolean mapped = worldFromRender != null && validMapping(worldFromRender);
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
				if (mapped) {
					frame.display.submit(poses, event.getSubmitNodeCollector(), camera, frame.light, worldFromRender);
				} else {
					frame.display.submit(poses, event.getSubmitNodeCollector(), camera, frame.light);
				}
			} finally {
				poses.popPose();
			}
		}
	}

	public static void submitAnchors(LcRenderAnchorContext context, SubmitNodeCollector collector,
	                          CameraRenderState camera, int light) {
		var worldFromRender = new Matrix4d(context.worldFromRender());
		boolean mapped = validMapping(worldFromRender);
		for (var frame : CURRENT.get()) {
			if (frame.binding == null) {
				continue;
			}
			var matrix = LcClientAttachments.renderMatrix(frame.binding, context);
			if (matrix != null) {
				var poses = new PoseStack();
				poses.mulPose(matrix.mul(frame.offset));
				if (mapped) {
					frame.display.submit(poses, collector, camera, light, worldFromRender);
				} else {
					frame.display.submit(poses, collector, camera, light);
				}
			}
		}
	}

	private static boolean validMapping(Matrix4dc matrix) {
		double determinant = matrix.determinant();
		return matrix.isFinite() && Double.isFinite(determinant) && determinant != 0;
	}

	private record Frame(Matrix4f matrix, ILcAnimationDisplay.Frame display, int light,
	                     LcClientAttachments.@Nullable Frame binding, Matrix4f offset) {
	}

	private record Placement(Matrix4f matrix, LcClientAttachments.@Nullable Frame binding, Matrix4f offset) {
	}
}
