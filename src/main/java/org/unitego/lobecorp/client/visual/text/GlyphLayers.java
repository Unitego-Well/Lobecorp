package org.unitego.lobecorp.client.visual.text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.Style;
import org.unitego.lobecorp.text.TextEffect;
import org.unitego.lobecorp.text.TextLayer;

public final class GlyphLayers {
	private GlyphLayers() {}
	@FunctionalInterface public interface Ink {
		TextRenderable.Styled create(float left, float top, int color, int shadow);
	}
	public static TextRenderable.Styled prepare(List<TextLayer> layers, Style style, BakedGlyph glyph, float left, float top, int color, int shadow,
			int position, double seconds, boolean nativeOutline, boolean outlinePass, Ink ink, Supplier<EffectGlyph> white, Consumer<TextRenderable.Styled> emit) {
		boolean mask = false;
		TextLayer.Outline outline = null;
		List<TextLayer.Shader> shaders = new ArrayList<>();
		for (var layer : layers) {
			if (layer instanceof TextEffect effect) {
				mask |= effect == TextEffect.MASK;
				top += effect.offset(position, seconds);
				if (!outlinePass) color = effect.color(color, position, seconds);
			} else if (layer instanceof TextLayer.Outline edge) outline = edge;
			else if (layer instanceof TextLayer.Shader material && !outlinePass && material.strength() > 0) shaders.add(material);
		}
		var body = ink.create(left, top, color, shadow);
		if (body == null) return null;
		float width = glyph.info().getAdvance(style.isBold());
		EffectGlyph solid = mask ? white.get() : null;
		if (outline != null && !nativeOutline) {
			int edge = color & 0xff000000 | outline.rgb();
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
				if (dx == 0 && dy == 0) continue;
				var border = mask ? block(solid, left + dx, top + dy, width, edge, style, List.of()) : ink.create(left + dx, top + dy, edge, 0);
				if (border != null) emit.accept(new MaterialGlyph(mask ? ((MaterialGlyph) border).surface() : border, style, List.of(), true));
			}
		}
		if (mask) return block(solid, left, top, width, color, style, shaders);
		return shaders.isEmpty() ? body : new MaterialGlyph(body, style, shaders);
	}

	private static MaterialGlyph block(EffectGlyph white, float left, float top, float width, int color, Style style, List<TextLayer.Shader> shaders) {
		return new MaterialGlyph(white.createEffect(left, top, left + width, top + 8, 0, color, 0, 0), style, shaders);
	}
}
