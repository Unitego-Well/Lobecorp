package org.unitego.lobecorp.registry.translation;

public final class DamageDeathTranslationKeys {
	static {
		register("magic_star", "a magic star", "魔法星弹");
		register("soul_compensation", "soul damage", "灵魂伤害");
		register("continuous_damage", "lingering damage", "持续伤害");
		register("work_retaliation", "work retaliation", "工作反噬");
	}

	private DamageDeathTranslationKeys() {}

	private static void register(String id, String english, String chinese) {
		var key = "death.attack.lobecorp." + id;
		TranslationRegistry.register(key, "%1$s died from " + english, "%1$s 死于" + chinese);
		TranslationRegistry.register(key + ".item", "%1$s died from " + english + " inflicted by %2$s using %3$s",
				"%1$s 死于 %2$s 使用 %3$s 造成的" + chinese);
		TranslationRegistry.register(key + ".player", "%1$s died from " + english + " while fighting %2$s",
				"%1$s 在与 %2$s 战斗时死于" + chinese);
	}
}
