package org.unitego.lobecorp.registry.translation;

import net.minecraft.world.entity.EquipmentSlot;

public interface EgoEquipmentTranslationKeys {
	String MAIN_OFF_HAND = TranslationRegistry.register("tooltip.lobecorp.equipment.main_off_hand", "When in Main Hand, Offhand:", "在主手，副手时：");
	String WHEN_IN_SLOTS = TranslationRegistry.register("tooltip.lobecorp.equipment.when_in_slots", "When in %s:", "在%s时：");
	String SLOT_SEPARATOR = TranslationRegistry.register("tooltip.lobecorp.equipment.slot_separator", ", ", "，");
	String SLOT_MAIN_HAND = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.main_hand", "Main Hand", "主手");
	String SLOT_OFF_HAND = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.off_hand", "Offhand", "副手");
	String SLOT_FEET = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.feet", "Feet", "脚部");
	String SLOT_LEGS = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.legs", "Legs", "腿部");
	String SLOT_CHEST = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.chest", "Chest", "胸部");
	String SLOT_HEAD = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.head", "Head", "头部");
	String SLOT_BODY = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.body", "Body", "身体");
	String SLOT_SADDLE = TranslationRegistry.register("tooltip.lobecorp.equipment.slot.saddle", "Saddle", "鞍位");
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

	static String slotName(EquipmentSlot slot) {
		return switch (slot) {
			case MAINHAND -> SLOT_MAIN_HAND;
			case OFFHAND -> SLOT_OFF_HAND;
			case FEET -> SLOT_FEET;
			case LEGS -> SLOT_LEGS;
			case CHEST -> SLOT_CHEST;
			case HEAD -> SLOT_HEAD;
			case BODY -> SLOT_BODY;
			case SADDLE -> SLOT_SADDLE;
		};
	}
}
