package org.unitego.lobecorp.text;

import org.unitego.seedoflight.api.text.ITextEffectStyle;
import org.unitego.seedoflight.api.text.TextEffect;
import org.unitego.seedoflight.api.text.TextEffects;
import org.unitego.seedoflight.api.text.TextLayer;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.unitego.seedoflight.client.visual.text.GlyphLayers;
import org.junit.jupiter.api.Test;
import org.unitego.seedoflight.client.visual.text.MaterialGlyph;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaskedGlyphTest {
	@Test void fontRelativeOutlineOffsetsTheSameBoldGlyphByItsNativeStep() {
		var style = Component.literal("恶").getStyle().withBold(true);
		var glyph = mock(BakedGlyph.class, RETURNS_DEEP_STUBS);
		when(glyph.info().getShadowOffset()).thenReturn(0.5F);
		var ink = mock(GlyphLayers.Ink.class);
		var body = mock(TextRenderable.Styled.class);
		when(ink.create(anyFloat(), anyFloat(), anyInt(), anyInt())).thenReturn(body);
		var result = GlyphLayers.prepare(List.of(new TextLayer.Outline(0, true)), style, glyph, 5, 9, -1, 0, 0, false, false, ink, () -> null);
		assertSame(body, assertInstanceOf(MaterialGlyph.class, result).surface());
		verify(ink).create(5, 9, -1, 0);
		verifyNoMoreInteractions(ink);
	}
	@Test void maskedOutlineAndUnknownShaderNeverSubmitSourceInk() {
		var provider = mock(Font.Provider.class, RETURNS_DEEP_STUBS);
		var glyph = mock(BakedGlyph.class, RETURNS_DEEP_STUBS);
		var ink = mock(TextRenderable.Styled.class);
		var rectangle = mock(TextRenderable.class);
		var shader = new TextLayer.Shader(Identifier.parse("example:unknown"), 1);
		var style = TextEffects.layers(Component.literal("字"), TextEffect.MASK, new TextLayer.Outline(0xff5500), shader).getStyle();
		when(provider.glyphs(style.getFont()).getGlyph('字')).thenReturn(glyph);
		when(glyph.info().getAdvance(false)).thenReturn(7f);
		when(glyph.createGlyph(anyFloat(), anyFloat(), anyInt(), anyInt(), eq(style), anyFloat(), anyFloat())).thenReturn(ink);
		when(provider.effect().createEffect(anyFloat(), anyFloat(), anyFloat(), anyFloat(), anyFloat(), anyInt(), anyInt(), anyFloat())).thenReturn(rectangle);
		var drawn = GlyphLayers.prepare(ITextEffectStyle.of(style).lobecorp$effects(), style, glyph, 0, 0, -1, -1, 0, false, false,
				(left, top, color, shadow) -> glyph.createGlyph(left, top, color, shadow, style, 0, 0), provider::effect);
		var material = assertInstanceOf(MaterialGlyph.class, drawn);
		assertSame(rectangle, material.surface());
		assertEquals(List.of(shader), material.shaders());
		verify(provider.effect()).createEffect(0, 0, 7, 8, 0, -1, 0, 0);
	}
}
