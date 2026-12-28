package org.unitego.lobecorp.client.visual.text;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;
import org.unitego.seedoflight.client.visual.text.MaterialGlyph;
import org.unitego.lobecorp.client.particle.screen.ScreenTextContent;
import org.unitego.seedoflight.api.text.TextLayer;

import java.util.ArrayList;
import java.util.List;

/// 演出标题复用扩展字形的局部材质，退场进度按字提供。
@NullMarked
public class CinematicText {

	private static final float TAIL_PADDING = 0.28F;
	private static final TextLayer.Shader DISSOLVE = new TextLayer.Shader(Lobecorp.id("cinematic_dissolve"), 0);
	private final Component text;
	private final int color;
	private List<Piece> pieces = List.of();
	private @Nullable Font font;
	private @Nullable Language language;
	private long epoch = -1;
	private boolean unicode, japanese;
	private float width, height;

	public CinematicText(String key, int color) {
		text = Component.translatable(key);
		this.color = color;
	}

	private static void capture(TextRenderable source, List<Piece> target) {
		var glyph = MaterialGlyph.from(source).append(DISSOLVE, target.size());
		var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
		target.add(new Piece(glyph, TextureSetup.singleTextureWithLightmap(glyph.textureView(), sampler), target.size()));
	}

	public void extract(GuiGraphicsExtractor graphics, float x, float y, float scale, float available,
	                    float opacity, float dissolve) {
		prepare();
		if (opacity <= 0 || dissolve >= 1 || pieces.isEmpty()) {
			return;
		}

		float fitted = Math.min(scale, available / Math.max(1, width));
		var pose = new Matrix3x2f(graphics.pose()).translate(x, y).scale(fitted);
		var scissor = graphics.peekScissorStack();
		int halfWidth = (int) Math.ceil(width / 2 + 2);
		int halfHeight = (int) Math.ceil(height / 2 + height * TAIL_PADDING + 2);
		var fullBounds = new ScreenRectangle(-halfWidth, -halfHeight, halfWidth * 2, halfHeight * 2).transformMaxBounds(pose);
		var bounds = scissor == null ? fullBounds : fullBounds.intersection(scissor);
		if (bounds == null) {
			return;
		}

		for (var piece : pieces) {
			float delay = pieces.size() <= 1 ? 0 : piece.order() / (float) (pieces.size() - 1) * 0.24F;
			float progress = dissolve <= 0 ? 0 : Math.clamp((dissolve - delay) / 0.76F, 0, 1);
			graphics.submitGuiElementRenderState(new GlyphState(pose, piece, opacity, progress, scissor, bounds));
		}
	}

	private void prepare() {
		var minecraft = Minecraft.getInstance();
		boolean currentUnicode = minecraft.options.forceUnicodeFont().get();
		boolean currentJapanese = minecraft.options.japaneseGlyphVariants().get();
		long currentEpoch = ScreenTextContent.layoutEpoch();
		if (font == minecraft.font && language == Language.getInstance() && epoch == currentEpoch
				&& unicode == currentUnicode && japanese == currentJapanese) {
			return;
		}

		font = minecraft.font;
		language = Language.getInstance();
		epoch = currentEpoch;
		unicode = currentUnicode;
		japanese = currentJapanese;
		var captured = new ArrayList<Piece>();
		var lines = font.split(text, Integer.MAX_VALUE);
		height = lines.size() * font.lineHeight;
		width = 0;
		float top = -height / 2;
		for (var line : lines) {
			float lineWidth = font.width(line);
			width = Math.max(width, lineWidth);
			font.prepareText(line, -lineWidth / 2, top, 0xFF000000 | color, false, false, 0)
					.visit(new Font.GlyphVisitor() {
						@Override
						public void acceptGlyph(TextRenderable.Styled glyph) {
							capture(glyph, captured);
						}

						@Override
						public void acceptEffect(TextRenderable effect) {
							capture(effect, captured);
						}
					});
			top += font.lineHeight;
		}
		pieces = List.copyOf(captured);
	}

	private record Piece(MaterialGlyph glyph, TextureSetup texture, int order) {
	}

	private record GlyphState(Matrix3x2fc pose, Piece piece, float opacity, float dissolve,
	                          @Nullable ScreenRectangle scissorArea,
	                          ScreenRectangle bounds) implements GuiElementRenderState {

		@Override
		public RenderPipeline pipeline() {
			return piece.glyph().guiPipeline();
		}

		@Override
		public TextureSetup textureSetup() {
			return piece.texture();
		}

		@Override
		public void buildVertices(VertexConsumer buffer) {
			piece.glyph().render(new Matrix4f().mul(pose), buffer, 0xF000F0, true, GlyphFrame.progress(dissolve, opacity), 0, 0);
		}
	}
}
