package org.unitego.lobecorp.mixin.text;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.text.ITextEffectStyle;
import org.unitego.lobecorp.text.TextEffect;

@Mixin(Style.class)
abstract class TextStyleMixin implements ITextEffectStyle {
	@Unique private List<TextEffect> lobecorp$effects;

	@Override
	public List<TextEffect> lobecorp$effects() { return lobecorp$effects; }

	@Override
	public Style lobecorp$withEffects(List<TextEffect> effects) {
		Style copy = ((Style) (Object) this).applyFormats();
		((TextStyleMixin) (Object) copy).lobecorp$effects = List.copyOf(effects);
		return copy;
	}

	@ModifyExpressionValue(method = {"withColor", "withShadowColor", "withBold", "withItalic", "withUnderlined", "withStrikethrough", "withObfuscated", "withClickEvent", "withHoverEvent", "withInsertion", "withFont", "applyFormat", "applyLegacyFormat", "applyFormats"}, at = @At(value = "NEW", target = "net/minecraft/network/chat/Style"))
	private Style lobecorp$carry(Style created) {
		((TextStyleMixin) (Object) created).lobecorp$effects = lobecorp$effects;
		return created;
	}

	@ModifyExpressionValue(method = "applyTo", at = @At(value = "NEW", target = "net/minecraft/network/chat/Style"))
	private Style lobecorp$inherit(Style created, Style parent) {
		((TextStyleMixin) (Object) created).lobecorp$effects = lobecorp$effects != null ? lobecorp$effects : ITextEffectStyle.of(parent).lobecorp$effects();
		return created;
	}

	@ModifyReturnValue(method = "equals", at = @At("RETURN"))
	private boolean lobecorp$equal(boolean equal, Object other) {
		return equal && Objects.equals(lobecorp$effects, ((ITextEffectStyle) other).lobecorp$effects());
	}

	@ModifyReturnValue(method = "hashCode", at = @At("RETURN"))
	private int lobecorp$hash(int hash) {
		return lobecorp$effects == null ? hash : 31 * hash + lobecorp$effects.hashCode();
	}
}
