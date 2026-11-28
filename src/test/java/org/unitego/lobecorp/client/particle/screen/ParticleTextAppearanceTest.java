package org.unitego.lobecorp.client.particle.screen;

import java.util.List;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.particle.text.ParticleTextStyle;
import org.unitego.lobecorp.text.ITextEffectStyle;
import org.unitego.lobecorp.text.TextEffect;
import org.unitego.lobecorp.text.TextLayer;
import static org.junit.jupiter.api.Assertions.*;

class ParticleTextAppearanceTest {
	@Test void defaultOutlinePreservesEffectsAndExplicitOverrides() {
		var styled = ITextEffectStyle.of(Style.EMPTY.withBold(true)).lobecorp$withEffects(List.of(TextEffect.MASK, TextEffect.WAVE));
		var result = ParticleTextStyle.outline(styled, 0xff181820);
		assertTrue(result.isBold());
		assertTrue(ParticleTextStyle.animated(result));
		assertEquals(List.of(TextEffect.MASK, TextEffect.WAVE, new TextLayer.Outline(0x181820)), ITextEffectStyle.of(result).lobecorp$effects());
		assertSame(result, ParticleTextStyle.outline(result, 0xff112233));
		var silent = ITextEffectStyle.of(styled).lobecorp$withEffects(List.of());
		assertSame(silent, ParticleTextStyle.outline(silent, -1));
		assertSame(styled, ParticleTextStyle.outline(styled, 0));
	}
	@Test void highlightOnlyAppearsDuringFirstFiveTicks() {
		assertEquals(0.48F, ScreenParticleRenderer.appearanceHighlight(0));
		assertEquals(0.12F, ScreenParticleRenderer.appearanceHighlight(2.5F));
		assertEquals(0F, ScreenParticleRenderer.appearanceHighlight(5));
		assertEquals(0F, ScreenParticleRenderer.appearanceHighlight(80));
	}
}
