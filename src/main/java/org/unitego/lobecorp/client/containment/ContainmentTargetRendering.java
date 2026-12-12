package org.unitego.lobecorp.client.containment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot;

import java.util.Optional;

public class ContainmentTargetRendering {
	private static final ContextKey<Optional<BlockPos>> TARGET = new ContextKey<>(Lobecorp.id("containment_work_target"));
	private static final int COLOR = 0xFFFFD081;
	private static final float RADIUS = 0.26F;
	private static final float LINE_WIDTH = 3;
	private static final Vec3 X_AXIS = new Vec3(RADIUS, 0, 0);
	private static final Vec3 Y_AXIS = new Vec3(0, RADIUS, 0);
	private static final Vec3 Z_AXIS = new Vec3(0, 0, RADIUS);

	public static void extract(ExtractLevelRenderStateEvent event) {
		var minecraft = Minecraft.getInstance();
		var work = ContainmentClient.work();
		var target = work != null && work.phase() == WorkSnapshot.Phase.ACTIVE && minecraft.screen == null
				&& !work.paused() && !minecraft.options.hideGui ? work.target() : Optional.<BlockPos>empty();
		event.getRenderState().setRenderData(TARGET, target);
	}

	public static void submit(SubmitCustomGeometryEvent event) {
		var state = event.getLevelRenderState();
		var target = state.getRenderData(TARGET);
		if (target == null || target.isEmpty()) {
			return;
		}

		var point = target.get().getCenter().subtract(state.cameraRenderState.pos);
		var stack = event.getPoseStack();
		stack.pushPose();
		stack.translate(point.x, point.y, point.z);
		event.getSubmitNodeCollector().submitCustomGeometry(stack, RenderTypes.lines(), (pose, vertices) -> {
			line(pose, vertices, X_AXIS);
			line(pose, vertices, Y_AXIS);
			line(pose, vertices, Z_AXIS);
		});
		stack.popPose();
	}

	private static void line(PoseStack.Pose pose, VertexConsumer vertices, Vec3 axis) {
		var normal = new Vector3f((float) axis.x, (float) axis.y, (float) axis.z).normalize();
		vertices.addVertex(pose, (float) -axis.x, (float) -axis.y, (float) -axis.z)
				.setColor(COLOR).setNormal(pose, normal).setLineWidth(LINE_WIDTH);
		vertices.addVertex(pose, (float) axis.x, (float) axis.y, (float) axis.z)
				.setColor(COLOR).setNormal(pose, normal).setLineWidth(LINE_WIDTH);
	}
}
