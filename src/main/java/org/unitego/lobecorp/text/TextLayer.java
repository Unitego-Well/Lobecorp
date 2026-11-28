package org.unitego.lobecorp.text;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

public sealed interface TextLayer permits TextEffect, TextLayer.Outline, TextLayer.Shader {
	Codec<Outline> OUTLINE = Codec.intRange(0, 0xffffff).fieldOf("outline").xmap(Outline::new, Outline::rgb).codec();
	Codec<Shader> SHADER = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.fieldOf("shader").forGetter(Shader::id),
			Codec.intRange(0, 15).optionalFieldOf("level", 0).forGetter(Shader::level)
	).apply(instance, Shader::new));
	Codec<TextLayer> CODEC = Codec.either(TextEffect.CODEC, Codec.either(OUTLINE, SHADER)).xmap(
			value -> value.map(effect -> effect, material -> material.map(outline -> outline, shader -> shader)),
			layer -> switch (layer) {
				case TextEffect effect -> Either.left(effect);
				case Outline outline -> Either.right(Either.left(outline));
				case Shader shader -> Either.right(Either.right(shader));
			});

	record Outline(int rgb) implements TextLayer {
		public Outline { if (rgb < 0 || rgb > 0xffffff) throw new IllegalArgumentException("RGB 超出范围"); }
	}
	record Shader(Identifier id, int level) implements TextLayer {
		public Shader {
			java.util.Objects.requireNonNull(id);
			if (level < 0 || level > 15) throw new IllegalArgumentException("材质等级超出范围");
		}
	}
}
