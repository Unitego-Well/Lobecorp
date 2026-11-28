package org.unitego.lobecorp.text;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.client.visual.text.GlyphLayers;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.visual.text.MaterialGlyph;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaskedGlyphTest {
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
		var output = new ArrayList<TextRenderable.Styled>();
		output.add(GlyphLayers.prepare(ITextEffectStyle.of(style).lobecorp$effects(), style, glyph, 0, 0, -1, -1, 0, 0, false, false,
				(left, top, color, shadow) -> glyph.createGlyph(left, top, color, shadow, style, 0, 0), provider::effect, output::add));
		assertEquals(9, output.size());
		for (var drawn : output) assertSame(rectangle, assertInstanceOf(MaterialGlyph.class, drawn).surface());
		assertEquals(List.of(shader), ((MaterialGlyph) output.getLast()).shaders());
		verify(provider.effect()).createEffect(0, 0, 7, 8, 0, -1, 0, 0);
	}
}
