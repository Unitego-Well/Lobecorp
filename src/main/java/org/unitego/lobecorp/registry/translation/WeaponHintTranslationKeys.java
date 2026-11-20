package org.unitego.lobecorp.registry.translation;

import java.util.Map;
import org.unitego.lobecorp.world.entity.skill.equipment.SuspendedBellMotion;

public interface WeaponHintTranslationKeys {
	String SKILLS = TranslationRegistry.register("hud.lobecorp.weapon.skills", "Skills", "技能");
	String COMBOS = TranslationRegistry.register("hud.lobecorp.weapon.combos", "Actions / Combos", "操作 / 连招");
	String ATTACK = TranslationRegistry.register("hud.lobecorp.weapon.attack", "Attack", "攻击");
	String USE = TranslationRegistry.register("hud.lobecorp.weapon.use", "Use", "使用");
	String SHORT = TranslationRegistry.register("hud.lobecorp.weapon.short", "Press %s", "按%s");
	String KEY_SUFFIX = TranslationRegistry.register("hud.lobecorp.weapon.key_suffix", "", "键");
	String LONG = TranslationRegistry.register("hud.lobecorp.weapon.long", "Hold %s", "长按%s");
	String RELEASE = TranslationRegistry.register("hud.lobecorp.weapon.release", "Release %s", "松开%s");
	String COOLDOWN = TranslationRegistry.register("hud.lobecorp.weapon.cooldown", "%s  %ss", "%s  %s秒");
	String UNKNOWN = TranslationRegistry.register("hud.lobecorp.weapon.skill", "Skill %s", "技能 %s");
	String PRIMARY = TranslationRegistry.register("hud.lobecorp.weapon.primary", "Normal attack", "普通攻击");
	String SECONDARY = TranslationRegistry.register("hud.lobecorp.weapon.secondary", "Special skill", "特殊技能");
	String AIM = TranslationRegistry.register("hud.lobecorp.weapon.aim", "Aim", "瞄准");
	String SHOOT = TranslationRegistry.register("hud.lobecorp.weapon.shoot", "Fire", "射击");
	String DIVE_CONDITION = TranslationRegistry.register("hud.lobecorp.weapon.dive_condition",
			"Air + sneak + look down: release to dive", "空中＋潜行＋低头：松开俯冲");
	String NEXT = TranslationRegistry.register("hud.lobecorp.weapon.next", "%s/%s", "%s/%s段");
	String STAGE_COUNT = TranslationRegistry.register("hud.lobecorp.weapon.stage_count", "%s stages", "共%s段");
	String CONFIG = TranslationRegistry.register("lobecorp.config.weaponHints", "Weapon hints", "武器提示");
	String SHOW_SKILLS = TranslationRegistry.register("lobecorp.config.weaponHints.skills", "Show skill list", "显示左下技能提示");
	String SHOW_COMBOS = TranslationRegistry.register("lobecorp.config.weaponHints.combos", "Show actions and combos", "显示右下操作与连招提示");
	Map<SuspendedBellMotion, String> ACTIONS = Map.ofEntries(
			Map.entry(SuspendedBellMotion.A1, action("a1", "Side swing", "横摆")),
			Map.entry(SuspendedBellMotion.AIR_SWING, action("air_swing", "Aerial swing", "空中挥锤")),
			Map.entry(SuspendedBellMotion.KICK, action("kick", "Aerial kick", "空中踢击")),
			Map.entry(SuspendedBellMotion.A2, action("a2", "Uppercut", "上挑")),
			Map.entry(SuspendedBellMotion.C1, action("c1", "Pursuit", "追钟")),
			Map.entry(SuspendedBellMotion.FOLD, action("fold", "Redirect swing", "折摆")),
			Map.entry(SuspendedBellMotion.GROUND_CAST, action("ground_cast", "Ground cast", "贴地索")),
			Map.entry(SuspendedBellMotion.THROW, action("throw", "Throw bell", "投锤")),
			Map.entry(SuspendedBellMotion.RECALL, action("recall", "Recall bell", "收锤")),
			Map.entry(SuspendedBellMotion.CHARGE, action("charge", "Charge swing", "蓄摆")),
			Map.entry(SuspendedBellMotion.BRACE, action("brace", "Tighten chain", "绷链")),
			Map.entry(SuspendedBellMotion.SPIN, action("spin", "Planted spin", "原地回旋")),
			Map.entry(SuspendedBellMotion.DIVE, action("dive", "Diving bell", "落钟")),
			Map.entry(SuspendedBellMotion.LAND, action("land", "Landing strike", "落地冲击")));

	static String action(String name, String english, String chinese) {
		return TranslationRegistry.register("hud.lobecorp.weapon.bell." + name, english, chinese);
	}
}
