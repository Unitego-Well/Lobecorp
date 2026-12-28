package org.unitego.lobecorp.client.particle.screen;

import java.util.List;
import net.minecraft.network.chat.Style;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;
import org.junit.jupiter.api.Test;
import org.unitego.seedoflight.client.particle.text.ParticleTextStyle;
import org.unitego.seedoflight.api.text.ITextEffectStyle;
import org.unitego.seedoflight.api.text.TextEffect;
import org.unitego.seedoflight.api.text.TextLayer;
import static org.junit.jupiter.api.Assertions.*;

class ParticleTextAppearanceTest {
	@Test void defaultOutlinePreservesEffectsAndExplicitOverrides() {
		var styled = ITextEffectStyle.of(Style.EMPTY.withBold(true)).lobecorp$withEffects(List.of(TextEffect.MASK, TextEffect.WAVE));
		var result = ParticleTextStyle.outline(styled, 0xff181820);
		assertTrue(result.isBold());
		assertFalse(ParticleTextStyle.animated(result));
		assertEquals(List.of(TextEffect.MASK, TextEffect.WAVE, new TextLayer.Outline(0x181820)), ITextEffectStyle.of(result).lobecorp$effects());
		assertSame(result, ParticleTextStyle.outline(result, 0xff112233));
		var silent = ITextEffectStyle.of(styled).lobecorp$withEffects(List.of());
		assertSame(silent, ParticleTextStyle.outline(silent, -1));
		assertSame(styled, ParticleTextStyle.outline(styled, 0));
	}
	@Test void damagePassesParticleAgeNotWallClockToShader() {
		var frame = GlyphFrame.damage(2.5F, 0.8F);
		assertTrue(frame.damageFlash());
		assertEquals(2.5F, frame.ageTicks());
		assertEquals(0.8F, frame.opacity());
	}
}
