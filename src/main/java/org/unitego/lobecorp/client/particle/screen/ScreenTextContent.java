package org.unitego.lobecorp.client.particle.screen;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.FormattedCharSequence;
import org.unitego.seedoflight.client.particle.text.ParticleTextStyle;
import org.unitego.seedoflight.client.visual.text.MaterialGlyph;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.*;

/// 普通文本跨帧复用字形和轮廓顶点，提交时只冻结二维矩阵与透明度。
@NullMarked
public class ScreenTextContent implements IScreenParticleContent {

	private static final int DEFAULT_TEXT_COLOR = -1;
	/// GUI 字体仍使用原版完整亮度的光照坐标。
	private static final int FULL_BRIGHT = 0xF000F0;
	private static long reloadEpoch;
	private final Component text;
	private final int outlineColor;
	private List<MaterialGlyph> pieces = List.of();
	private List<Batch> batches = List.of();
	private @Nullable Font cachedFont;
	private @Nullable Language language;
	private boolean unicode;
	private boolean japanese;
	private boolean animated;
	private List<FormattedCharSequence> lines = List.of();
	private int[] lineWidths = new int[0];
	private long epoch = -1;
	private long preparedTick = Long.MIN_VALUE;
	private float width;
	private float height;

	public ScreenTextContent(Component text, int outlineColor) {
		var level = Minecraft.getInstance().level;
		var ops = level == null ? NbtOps.INSTANCE : level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		var encoded = ComponentSerialization.CODEC.encodeStart(ops, Objects.requireNonNullElse(text, Component.empty())).result();
		this.text = encoded.flatMap(value -> ComponentSerialization.CODEC.parse(ops, value).result()).orElseGet(Component::empty);
		this.outlineColor = outlineColor;
	}

	public static void invalidateLayouts() {
		reloadEpoch++;
	}

	public static long layoutEpoch() {
		return reloadEpoch;
	}

	@Override
	public float width() {
		ensurePrepared();
		return width;
	}

	@Override
	public float height() {
		ensurePrepared();
		return height;
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, float opacity) {
		extract(graphics, opacity, 0);
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, float opacity, float highlight) {
		extract(graphics, new GlyphFrame(GlyphFrame.STILL.rotation(), GlyphFrame.UNIT, 0, 0, Math.min(opacity, 1), highlight));
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, GlyphFrame frame) {
		ensurePrepared();
		if (!(frame.opacity() > 0) || batches.isEmpty()) {
			return;
		}

		refreshMaterials();
		var pose = new Matrix3x2f(graphics.pose());
		var scissor = graphics.peekScissorStack();
		int halfWidth = (int) Math.ceil(width / 2);
		int halfHeight = (int) Math.ceil(height / 2);
		var bounds = new ScreenRectangle(-halfWidth, -halfHeight, halfWidth * 2, halfHeight * 2).transformMaxBounds(pose);
		if (scissor != null) {
			bounds = bounds.intersection(scissor);
		}

		if (bounds == null) {
			return;
		}

		for (var batch : batches) {
			graphics.submitGuiElementRenderState(new MeshState(pose, batch, frame, scissor, bounds));
		}
	}

	private void ensurePrepared() {
		var minecraft = Minecraft.getInstance();
		var currentLanguage = Language.getInstance();
		boolean currentUnicode = minecraft.options.forceUnicodeFont().get();
		boolean currentJapanese = minecraft.options.japaneseGlyphVariants().get();
		long tick = minecraft.level == null ? Long.MIN_VALUE : minecraft.level.getGameTime();
		if (epoch == reloadEpoch && cachedFont == minecraft.font && language == currentLanguage
				&& unicode == currentUnicode && japanese == currentJapanese) {
			if (animated && preparedTick != tick) {
				preparedTick = tick;
				prepare(cachedFont);
			}
			return;
		}

		cachedFont = minecraft.font;
		language = currentLanguage;
		unicode = currentUnicode;
		japanese = currentJapanese;
		epoch = reloadEpoch;
		preparedTick = tick;
		lines = cachedFont.split(text, Integer.MAX_VALUE);
		lineWidths = lines.stream().mapToInt(cachedFont::width).toArray();
		prepare(cachedFont);
	}

	private void prepare(Font font) {
		var preparedPieces = new ArrayList<MaterialGlyph>();
		float lineTop = -lines.size() * font.lineHeight / 2F;
		float logicalWidth = 0;
		animated = false;
		for (int indexLine = 0; indexLine < lines.size(); indexLine++) {
			var line = lines.get(indexLine);
			float lineWidth = lineWidths[indexLine];
			logicalWidth = Math.max(logicalWidth, lineWidth);
			FormattedCharSequence styled = sink -> line.accept((index, style, codepoint) ->
					sink.accept(index, ParticleTextStyle.outline(style, outlineColor), codepoint));
			var prepared = font.prepareText(styled, -lineWidth / 2, lineTop, DEFAULT_TEXT_COLOR, false, false, 0);
			prepared.visit(new Font.GlyphVisitor() {
				@Override
				public void acceptGlyph(TextRenderable.Styled glyph) {
					animated |= ParticleTextStyle.animated(glyph.style());
					preparedPieces.add(MaterialGlyph.from(glyph));
				}

				@Override
				public void acceptEffect(TextRenderable effect) {
					preparedPieces.add(MaterialGlyph.from(effect));
				}
			});
			lineTop += font.lineHeight;
		}

		width = logicalWidth;
		height = lines.size() * font.lineHeight;
		for (var material : preparedPieces) {
			width = Math.max(width, 2 * Math.max(Math.abs(material.left()), Math.abs(material.right())));
			height = Math.max(height, 2 * Math.max(Math.abs(material.top()), Math.abs(material.bottom())));
		}

		pieces = List.copyOf(preparedPieces);
		createBatches();
	}

	/// 字体拥有纹理视图，这里只比较借用引用，不能关闭。
	@SuppressWarnings("resource")
	private void refreshMaterials() {
		for (var batch : batches) {
			for (var piece : batch.pieces()) {
				if (piece.guiPipeline() != batch.material().pipeline()
						|| piece.textureView() != batch.material().texture()) {
					createBatches();
					return;
				}
			}
		}
	}

	private void createBatches() {
		Map<Material, List<MaterialGlyph>> grouped = new LinkedHashMap<>();
		for (var piece : pieces) {
			var material = new Material(piece.guiPipeline(), piece.textureView());
			grouped.computeIfAbsent(material, _ -> new ArrayList<>()).add(piece);
		}

		var preparedBatches = new ArrayList<Batch>();
		grouped.forEach((material, selected) -> preparedBatches.add(createBatch(material, selected)));

		batches = List.copyOf(preparedBatches);
	}

	private Batch createBatch(Material material, List<MaterialGlyph> selected) {
		var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
		return new Batch(material, TextureSetup.singleTextureWithLightmap(material.texture(), sampler), List.copyOf(selected));
	}

	private record Material(RenderPipeline pipeline, GpuTextureView texture) {
	}

	private record Batch(Material material, TextureSetup texture, List<MaterialGlyph> pieces) {
	}

	private record MeshState(Matrix3x2fc pose, Batch batch, GlyphFrame frame, @Nullable ScreenRectangle scissorArea,
	                         ScreenRectangle bounds) implements GuiElementRenderState {

		@Override
		public RenderPipeline pipeline() {
			return batch.material().pipeline();
		}

		@Override
		public TextureSetup textureSetup() {
			return batch.texture();
		}

		@Override
		public void buildVertices(VertexConsumer buffer) {
			var transform = new Matrix4f().mul(pose);
			for (var piece : batch.pieces()) piece.render(transform, buffer, FULL_BRIGHT, true, frame, 0, 0);
		}
	}
}
