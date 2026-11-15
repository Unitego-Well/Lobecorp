package org.unitego.lobecorp.registry.translation;

import java.util.Map;

public interface WeaponHintTranslationKeys {
	String SKILLS = TranslationRegistry.register("hud.lobecorp.weapon.skills", "Skills", "技能");
	String COMBOS = TranslationRegistry.register("hud.lobecorp.weapon.combos", "Actions / Combos", "操作 / 连招");
	String ATTACK = TranslationRegistry.register("hud.lobecorp.weapon.attack", "Attack", "攻击");
	String USE = TranslationRegistry.register("hud.lobecorp.weapon.use", "Use", "使用");
	String SHORT = TranslationRegistry.register("hud.lobecorp.weapon.short", "Tap %s", "短按 %s");
	String LONG = TranslationRegistry.register("hud.lobecorp.weapon.long", "Hold %s", "长按 %s");
	String RELEASE = TranslationRegistry.register("hud.lobecorp.weapon.release", "Release %s", "松开 %s");
	String COOLDOWN = TranslationRegistry.register("hud.lobecorp.weapon.cooldown", "%s  %.1fs", "%s  %.1f秒");
	String UNKNOWN = TranslationRegistry.register("hud.lobecorp.weapon.skill", "Skill %s", "技能 %s");
	String PRIMARY = TranslationRegistry.register("hud.lobecorp.weapon.primary", "Normal attack", "普通攻击");
	String SECONDARY = TranslationRegistry.register("hud.lobecorp.weapon.secondary", "Special skill", "特殊技能");
	String AIM = TranslationRegistry.register("hud.lobecorp.weapon.aim", "Aim", "瞄准");
	String DIVE_CONDITION = TranslationRegistry.register("hud.lobecorp.weapon.dive_condition",
			"Air + sneak + look down: release to dive", "空中＋潜行＋低头：松开俯冲");
	String NEXT = TranslationRegistry.register("hud.lobecorp.weapon.next", "Next strike %s / %s", "接下一段 %s / %s");
	String CONFIG = TranslationRegistry.register("lobecorp.config.weaponHints", "Weapon hints", "武器提示");
	String SHOW_SKILLS = TranslationRegistry.register("lobecorp.config.weaponHints.skills", "Show skill list", "显示左下技能提示");
	String SHOW_COMBOS = TranslationRegistry.register("lobecorp.config.weaponHints.combos", "Show actions and combos", "显示右下操作与连招提示");
	Map<String, String> ACTIONS = Map.ofEntries(
			Map.entry("a1", action("a1", "Side swing", "横摆")),
			Map.entry("air_swing", action("air_swing", "Aerial swing", "空中挥锤")),
			Map.entry("kick", action("kick", "Aerial kick", "空中踢击")),
			Map.entry("a2", action("a2", "Uppercut", "上挑")),
			Map.entry("c1", action("c1", "Pursuit", "追钟")),
			Map.entry("fold", action("fold", "Redirect swing", "折摆")),
			Map.entry("ground_cast", action("ground_cast", "Ground cast", "贴地索")),
			Map.entry("throw", action("throw", "Throw bell", "投锤")),
			Map.entry("recall", action("recall", "Recall bell", "收锤")),
			Map.entry("charge", action("charge", "Charge swing", "蓄摆")),
			Map.entry("brace", action("brace", "Tighten chain", "绷链")),
			Map.entry("spin", action("spin", "Planted spin", "原地回旋")),
			Map.entry("dive", action("dive", "Diving bell", "落钟")),
			Map.entry("land", action("land", "Landing strike", "落地冲击")));

	static String action(String name, String english, String chinese) {
		return TranslationRegistry.register("hud.lobecorp.weapon.bell." + name, english, chinese);
	}
}
