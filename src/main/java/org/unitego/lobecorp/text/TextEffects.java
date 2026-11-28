package org.unitego.lobecorp.text;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class TextEffects {
	private TextEffects() {}

	public static MutableComponent with(Component text, TextEffect... effects) {
		var style = ITextEffectStyle.of(text.getStyle()).lobecorp$withEffects(List.of(effects));
		return text.copy().setStyle(style);
	}

	public static MutableComponent without(Component text) {
		return with(text);
	}
}
