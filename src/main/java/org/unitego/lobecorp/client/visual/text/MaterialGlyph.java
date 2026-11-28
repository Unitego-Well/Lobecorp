package org.unitego.lobecorp.client.visual.text;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4fc;
import org.unitego.lobecorp.text.TextLayer;

public record MaterialGlyph(TextRenderable surface, Style style, TextLayer.Shader shader) implements TextRenderable.Styled {
	@Override public void render(Matrix4fc pose, VertexConsumer vertices, int light, boolean flat) { surface.render(pose, vertices, light, flat); }
	@Override public RenderType renderType(Font.DisplayMode mode) { return renderType(mode, false); }
	@Override public RenderType renderType(Font.DisplayMode mode, boolean blur) {
		var original = surface.renderType(mode, blur);
		return shader == null ? original : TextShaderRegistry.select(shader, original);
	}
	@Override public GpuTextureView textureView() { return surface.textureView(); }
	@Override public RenderPipeline guiPipeline() { return shader == null ? surface.guiPipeline() : TextShaderRegistry.select(shader, surface.guiPipeline()); }
	@Override public float left() { return surface.left(); }
	@Override public float top() { return surface.top(); }
	@Override public float right() { return surface.right(); }
	@Override public float bottom() { return surface.bottom(); }
}
