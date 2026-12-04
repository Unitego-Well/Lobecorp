package org.unitego.lobecorp.registry.translation;

import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

public final class AbnormalityCatalogTranslationKeys {
	static {
		AbnormalityCatalog.defined().entries().forEach(AbnormalityCatalogTranslationKeys::register);
	}

	private AbnormalityCatalogTranslationKeys() {}

	private static void register(AbnormalityCatalog.Entry entry) {
		TranslationRegistry.register(entry.key("name"), entry.english(), entry.chinese());
		entry.code().ifPresent(code -> TranslationRegistry.register(entry.key("code"), "Designation " + code, "编号 " + code));
		entry.toolMode().ifPresent(mode -> {
			String english = switch (mode) {
				case INSTANT -> "Use once";
				case CHANNELLED -> "Hold to use";
				case BORROWED -> "Borrow and return";
			};
			String chinese = switch (mode) {
				case INSTANT -> "单次使用";
				case CHANNELLED -> "持续使用";
				case BORROWED -> "借用与归还";
			};
			TranslationRegistry.register(entry.key("tool"), entry.toolEnglish().orElse(english), entry.toolChinese().orElse(chinese));
		});
		entry.disguiseEnglish().ifPresent(english ->
				TranslationRegistry.register(entry.key("disguise"), english, entry.disguiseChinese().orElseThrow()));
	}
}
