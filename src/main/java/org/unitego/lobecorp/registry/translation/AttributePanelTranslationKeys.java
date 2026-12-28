package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

/// 玩家详情面板的名称、说明和运算提示。
public interface AttributePanelTranslationKeys {
	String PREFIX = "screen.lobecorp.attribute.";
	String CLICK = register(PREFIX + "click", "Click for details", "点击查看详情");
	String ENTRIES = register(PREFIX + "entries", "Modifiers", "条目");
	String BONUSES = register(PREFIX + "bonuses", "Bonuses", "加成");
	String EMPTY = register(PREFIX + "empty", "None", "无");
	String DESCRIPTION = register(PREFIX + "description", "%s attribute", "%s属性");
	String DAMAGE = register(PREFIX + "damage", "Damage taken as a fraction of incoming damage.", "显示实际承伤比例，数值越低，受到的伤害越少。");
	String BASE = register(PREFIX + "base", "%s of base", "基础值 %s");
	String TOTAL = register(PREFIX + "total", "Total ×%s", "总值 ×%s");
	String FORTITUDE = register(PREFIX + "fortitude", "Fortitude", "勇气");
	String PRUDENCE = register(PREFIX + "prudence", "Prudence", "谨慎");
	String TEMPERANCE = register(PREFIX + "temperance", "Temperance", "自律");
	String JUSTICE = register(PREFIX + "justice", "Justice", "正义");
	String PHYSICAL = register(PREFIX + "physical", "Physical resistance", "物理抗性");
	String SPIRIT = register(PREFIX + "spirit", "Mental resistance", "精神抗性");
	String EROSION = register(PREFIX + "erosion", "Erosion resistance", "侵蚀抗性");
	String SOUL = register(PREFIX + "soul", "Soul resistance", "灵魂抗性");
}
