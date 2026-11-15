package org.unitego.lobecorp.registry.translation;

public interface EgoEquipmentTranslationKeys {
	String MAIN_OFF_HAND = TranslationRegistry.register("tooltip.lobecorp.equipment.main_off_hand", "Main Hand / Offhand", "主手／副手");
	String BACK = TranslationRegistry.register("tooltip.lobecorp.equipment.back", "Back", "后背");
	String CANNOT_USE = TranslationRegistry.register("tooltip.lobecorp.equipment.cannot_use", "Current attributes do not meet the usage requirements.", "当前属性不满足使用条件。");
	String LEVEL = TranslationRegistry.register("tooltip.lobecorp.equipment.level", "Danger level: %s", "危险等级：%s");
	String REQUIREMENT = TranslationRegistry.register("tooltip.lobecorp.equipment.requirement", "%s requirement: %s", "%s要求：%s");
	String RAW_REQUIREMENT = TranslationRegistry.register("tooltip.lobecorp.equipment.raw_requirement", "%s attribute threshold: %s", "%s属性阈值：%s");
	String FORTITUDE = TranslationRegistry.register("tooltip.lobecorp.equipment.fortitude", "Fortitude", "勇气");
	String PRUDENCE = TranslationRegistry.register("tooltip.lobecorp.equipment.prudence", "Prudence", "谨慎");
	String TEMPERANCE = TranslationRegistry.register("tooltip.lobecorp.equipment.temperance", "Temperance", "自律");
	String JUSTICE = TranslationRegistry.register("tooltip.lobecorp.equipment.justice", "Justice", "正义");
	String COMPOSITE = TranslationRegistry.register("tooltip.lobecorp.equipment.composite", "Composite", "综合");
	String PENDING = TranslationRegistry.register("tooltip.lobecorp.equipment.pending", "Pending: %s", "未完成：%s");
	String PENDING_COMPREHENSION_TETH = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.comprehension_teth", "Pending equipment feature; see migration notes.", "专属效果尚未定义。");
	String PENDING_COMPREHENSION_HE = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.comprehension_he", "Pending equipment feature; see migration notes.", "专属效果尚未定义。");
	String PENDING_TOUGH = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.tough", "Pending equipment feature; see migration notes.", "发型资格判定系统尚未实现。");
	String PENDING_HARMONY = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.harmony", "Pending equipment feature; see migration notes.", "30%强化的生命消耗量尚未定义。");
	String PENDING_SANGUINE_DESIRE = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.sanguine_desire", "Pending equipment feature; see migration notes.", "自律低于III时的增伤幅度未定义，对应4%精神代价暂不启用。");
	String PENDING_EXUVIAE = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.exuviae", "Pending equipment feature; see migration notes.", "25%易伤效果的幅度与持续时间尚未定义。");
	String PENDING_SPORE = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.spore", "Pending equipment feature; see migration notes.", "25%易伤效果的幅度与持续时间尚未定义。");
	String PENDING_COBALT_SCAR = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.cobalt_scar", "Pending equipment feature; see migration notes.", "攻击叠加物理伤害的幅度与时长未定义；低血50%增伤已实现。");
	String PENDING_BLACK_SWAN = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.black_swan", "Pending equipment feature; see migration notes.", "反伤概率与比例尚未定义；二连击已实现。");
	String PENDING_MOONLIGHT = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.moonlight", "Pending equipment feature; see migration notes.", "同房间护盾依赖设施科技，容量与时长缺失；15%三段侵蚀伤害已实现。");
	String PENDING_PARADISE_LOST = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.paradise_lost", "Pending equipment feature; see migration notes.", "白夜收容资格、特殊护盾与再生反应堆系统缺失；普通尖刺、减速与自疗已实现。");
	String PENDING_TWILIGHT = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.twilight", "Pending equipment feature; see migration notes.", "特殊攻击内容与间隔尚未定义；四色伤害与111要求已实现。");
	String PENDING_SMILE = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.smile", "Pending equipment feature; see migration notes.", "特殊范围攻击尺寸、减速幅度与时长尚未定义；单目标序列与每日击杀加成已实现。");
	String PENDING_RED_EYES_TACHI = TranslationRegistry.register("tooltip.lobecorp.equipment.pending.red_eyes_tachi", "Pending equipment feature; see migration notes.", "狩猎状态启动条件尚未定义。");
}
