package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface JadeTranslationKeys {
	String PLUGIN = register("config.jade.plugin_seed_of_light.entity_information", "Seed of Light entity information", "光之种实体信息");
	String RESISTANCES = register("jade.seed_of_light.resistances", "Damage multipliers", "四色抗性（承伤系数）");
	String PHYSICS = register("jade.seed_of_light.physics", " Physical: %s", " 物理：%s");
	String SPIRIT = register("jade.seed_of_light.spirit", " Spirit: %s", " 精神：%s");
	String EROSION = register("jade.seed_of_light.erosion", " Erosion: %s", " 侵蚀：%s");
	String THE_SOUL = register("jade.seed_of_light.the_soul", " Soul: %s", " 灵魂：%s");
	String RATIONALITY = register("jade.seed_of_light.rationality", "Rationality: %s / %s", "理智值：%s / %s");
	String SOUL = register("jade.seed_of_light.soul", "Soul: %s / %s", "灵魂值：%s / %s");
}
