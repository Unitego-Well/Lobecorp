package org.unitego.lobecorp.text;

import java.util.List;
import net.minecraft.network.chat.Style;
import org.jspecify.annotations.Nullable;

public interface ITextEffectStyle {
	@Nullable List<TextEffect> lobecorp$effects();

	Style lobecorp$withEffects(List<TextEffect> effects);

	static ITextEffectStyle of(Style style) {
		return (ITextEffectStyle) (Object) style;
	}
}
