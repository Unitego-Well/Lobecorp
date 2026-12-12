package org.unitego.lobecorp.config.client;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;
import org.unitego.lobecorp.registry.translation.ClientConfigTranslationKeys;

public enum QueenCalloutPlacement implements TranslatableEnum {
	FREE,
	FIT;

	@Override
	public Component getTranslatedName() {
		return Component.translatable(switch (this) {
			case FREE -> ClientConfigTranslationKeys.QUEEN_CALLOUT_FREE;
			case FIT -> ClientConfigTranslationKeys.QUEEN_CALLOUT_FIT;
		});
	}
}
