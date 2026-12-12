package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface JadeTranslationKeys {
	String PLUGIN = register("config.jade.plugin_lobecorp.entity_information", "Lobecorp entity information", "脑叶公司实体信息");
	String RESISTANCES = register("jade.lobecorp.resistances", "Damage multipliers", "四色抗性（承伤系数）");
	String PHYSICS = register("jade.lobecorp.physics", " Physical: %s", " 物理：%s");
	String SPIRIT = register("jade.lobecorp.spirit", " Spirit: %s", " 精神：%s");
	String EROSION = register("jade.lobecorp.erosion", " Erosion: %s", " 侵蚀：%s");
	String THE_SOUL = register("jade.lobecorp.the_soul", " Soul: %s", " 灵魂：%s");
	String RATIONALITY = register("jade.lobecorp.rationality", "Rationality: %s / %s", "理智值：%s / %s");
	String SOUL = register("jade.lobecorp.soul", "Soul: %s / %s", "灵魂值：%s / %s");
}
