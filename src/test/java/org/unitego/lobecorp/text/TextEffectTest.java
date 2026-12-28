package org.unitego.lobecorp.text;

import org.unitego.seedoflight.api.text.ITextEffectStyle;
import org.unitego.seedoflight.api.text.TextEffect;
import org.unitego.seedoflight.api.text.TextEffects;
import org.unitego.seedoflight.api.text.TextLayer;
import org.unitego.seedoflight.api.text.TextBlend;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TextEffectTest {
	@Test void shaderStackCodecPreservesOrderStrengthAndLegacyDefaults() {
		var old = TextLayer.SHADER.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"shader\":\"seed_of_light:scanline\"}")).getOrThrow();
		assertEquals(TextBlend.REPLACE, old.blend());
		assertEquals(1F, old.strength());
		var stack = List.<TextLayer>of(old, new TextLayer.Shader(old.id(), 1, TextBlend.NORMAL, 0.5F));
		var codec = TextLayer.CODEC.listOf();
		assertEquals(stack, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, stack).getOrThrow()).getOrThrow());
		assertThrows(IllegalArgumentException.class, () -> new TextLayer.Shader(old.id(), 0, TextBlend.ADD, Float.NaN));
	}
	@Test
	void materialLayersSurviveNetworkAndKeepSourceText() {
		var shader = new TextLayer.Shader(Identifier.parse("seed_of_light:scanline"), 3);
		var text = TextEffects.layers(Component.literal("密 文"), TextEffect.MASK, new TextLayer.Outline(0x58cff5), shader);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		try {
			ComponentSerialization.STREAM_CODEC.encode(buffer, text);
			var restored = ComponentSerialization.STREAM_CODEC.decode(buffer);
			assertEquals("密 文", restored.getString());
			assertEquals(List.of(TextEffect.MASK, new TextLayer.Outline(0x58cff5), shader), ITextEffectStyle.of(restored.getStyle()).lobecorp$effects());
		} finally { buffer.release(); }
	}
	@Test
	void translatedArgumentSurvivesNetworkWithoutStylingItsSibling() {
		var name = TextEffects.with(Component.literal("名称"), TextEffect.WAVE, TextEffect.SHINE);
		var line = Component.translatable("chat.type.text", name, Component.literal("正文"));
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		try {
			ComponentSerialization.STREAM_CODEC.encode(buffer, line);
			var restored = (TranslatableContents) ComponentSerialization.STREAM_CODEC.decode(buffer).getContents();
			assertEquals("chat.type.text", restored.getKey());
			assertEquals(name, restored.getArgs()[0]);
			assertEquals("正文", restored.getArgs()[1]);
			assertEquals(0, buffer.readableBytes());
		} finally {
			buffer.release();
		}
	}
	@Test
	void componentRoundTripRetainsOverridesAndInheritance() {
		var plain = Component.literal("普通");
		var marked = TextEffects.with(Component.literal("标题"), TextEffect.SHINE);
		marked.append(TextEffects.without(plain));
		var codec = ComponentSerialization.CODEC;
		var restored = codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, marked).getOrThrow()).getOrThrow();
		assertEquals(marked, restored);
		assertEquals(List.of(TextEffect.SHINE), ITextEffectStyle.of(Style.EMPTY.withBold(true).applyTo(restored.getStyle())).lobecorp$effects());
		assertEquals(List.of(), ITextEffectStyle.of(restored.getSiblings().getFirst().getStyle().applyTo(restored.getStyle())).lobecorp$effects());
		assertNull(ITextEffectStyle.of(plain.getStyle()).lobecorp$effects());
	}
	@Test
	void orderedEffectsAndExplicitDisableRoundTrip() {
		var codec = TextEffect.CODEC.listOf();
		for (var effects : List.of(List.of(TextEffect.SHINE, TextEffect.WAVE), List.<TextEffect>of())) {
			var encoded = codec.encodeStart(JsonOps.INSTANCE, effects).getOrThrow();
			assertEquals(effects, codec.parse(JsonOps.INSTANCE, encoded).getOrThrow());
		}
	}

	@Test
	void gradientIsStaticAndWaveDoesNotRecolor() {
		int base = 0x76112233;
		assertEquals(TextEffect.GRADIENT.color(base, 3, 0), TextEffect.GRADIENT.color(base, 3, 30));
		assertEquals(base, TextEffect.WAVE.color(base, 3, 30));
		assertNotEquals(TextEffect.WAVE.offset(3, 0), TextEffect.WAVE.offset(3, 1));
		assertEquals(0x76ffffff, TextEffect.SHINE.color(base, 0, 0));
	}
}
