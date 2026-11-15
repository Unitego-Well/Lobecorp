package org.unitego.lobecorp.config.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;

public class WeaponHintConfig {
	public static final ModConfigSpec.BooleanValue SKILLS;
	public static final ModConfigSpec.BooleanValue COMBOS;

	static {
		synchronized (ClientConfig.class) {
			var builder = ClientConfig.section("weaponHints", WeaponHintTranslationKeys.CONFIG);
			SKILLS = builder.translation(WeaponHintTranslationKeys.SHOW_SKILLS).define("skills", true);
			COMBOS = builder.translation(WeaponHintTranslationKeys.SHOW_COMBOS).define("combos", true);
			builder.pop();
		}
	}

	public static void init() {
	}
}
