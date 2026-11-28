package org.unitego.lobecorp.mixin.text;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.text.ITextEffectStyle;
import org.unitego.lobecorp.text.TextEffect;

@Mixin(Style.Serializer.class)
abstract class TextStyleCodecMixin {
	@ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
	private static MapCodec<Style> lobecorp$extend(MapCodec<Style> vanilla) {
		return RecordCodecBuilder.mapCodec(instance -> instance.group(
				vanilla.forGetter((Style style) -> style),
				TextEffect.CODEC.listOf().optionalFieldOf("lobecorp:effects").forGetter((Style style) -> Optional.ofNullable(ITextEffectStyle.of(style).lobecorp$effects()))
		).apply(instance, (style, effects) -> effects.map(ITextEffectStyle.of(style)::lobecorp$withEffects).orElse(style)));
	}
}
