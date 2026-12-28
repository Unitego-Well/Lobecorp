package org.unitego.lobecorp.registry.translation;

public interface EquipmentRequirementTranslationKeys {
	String TITLE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.title", "Usage requirements", "使用要求");
	String ENTRY = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.entry", "%s (%s): %s", "%s（%s）：%s");
	String MISSING = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.missing", "Requires %s %s", "需要%s %s");
	String FORTITUDE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.fortitude", "Fortitude", "勇气");
	String PRUDENCE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.prudence", "Prudence", "谨慎");
	String TEMPERANCE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.temperance", "Temperance", "自律");
	String JUSTICE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.justice", "Justice", "正义");
	String COMPOSITE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.composite", "Composite", "综合");
	String RATING = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.rating", "rating", "评级");
	String RAW_VALUE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.raw_value", "raw value", "原值");
	String EFFECTIVE_VALUE = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.effective_value", "effective value", "有效值");
	String AT_LEAST = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.at_least", "≥ %s", "≥ %s");
	String AT_MOST = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.at_most", "≤ %s", "≤ %s");
	String BETWEEN = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.between", "≥ %s and ≤ %s", "≥ %s 且 ≤ %s");
	String ONE_OF = TranslationRegistry.register("tooltip.seed_of_light.equipment_requirements.one_of", "= any of {%s}", "= {%s} 中任一值");
}
