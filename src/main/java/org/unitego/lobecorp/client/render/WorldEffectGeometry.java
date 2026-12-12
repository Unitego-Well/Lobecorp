package org.unitego.lobecorp.client.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;

import java.util.function.Consumer;

public class WorldEffectGeometry {
	private static final RenderType SOLID = type("world_effect_solid", false, false);
	private static final RenderType SOLID_REVERSE = type("world_effect_solid_reverse", false, true);
	private static final RenderType TRAIL = type("world_effect_trail", true, false);
	private static final RenderType TRAIL_REVERSE = type("world_effect_trail_reverse", true, true);

	public static void draw(@Nullable Matrix4fc view, boolean translucent, Consumer<VertexConsumer> geometry) {
		IrisRenderBridge.nativeDraw(() -> {
			var stack = RenderSystem.getModelViewStack();
			stack.pushMatrix();
			try {
				if (view != null) {
					stack.mul(view);
				}
				var builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
				geometry.accept(builder);
				var mesh = builder.build();
				if (mesh != null) {
					boolean reverse = IrisRenderBridge.reverseDepth();
					var type = translucent ? (reverse ? TRAIL_REVERSE : TRAIL) : (reverse ? SOLID_REVERSE : SOLID);
					type.draw(mesh);
				}
			} finally {
				stack.popMatrix();
			}
		});
	}

	public static void vertex(VertexConsumer output, Vec3 point, int color) {
		output.addVertex((float) point.x, (float) point.y, (float) point.z).setColor(color);
	}

	private static RenderType type(String name, boolean translucent, boolean reverse) {
		var builder = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
				.withLocation(Lobecorp.id("pipeline/" + name))
				.withVertexShader("core/position_color").withFragmentShader("core/position_color")
				.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
				.withDepthStencilState(new DepthStencilState(reverse ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.LESS_THAN_OR_EQUAL, !translucent))
				.withCull(false);
		if (translucent) {
			builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
		}
		return RenderType.create(name, RenderSetup.builder(builder.build()).createRenderSetup());
	}
}
