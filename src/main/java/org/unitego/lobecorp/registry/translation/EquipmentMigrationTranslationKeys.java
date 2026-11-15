package org.unitego.lobecorp.registry.translation;

public interface EquipmentMigrationTranslationKeys {
	String ACTION_TIMING = TranslationRegistry.register(
			"item.lobecorp.equipment.pending.action_timing",
			"Pending: action timing is undefined. The current multi-hit resolution is a migration compatibility setting, not an original animation rule.",
			"缺定义：动作时序未定义；现有多段结算仅为迁移兼容，不代表旧项目动作时序。");
	String RED_EYES_COMBAT_SPEED = TranslationRegistry.register(
			"item.lobecorp.red_eyes_weapon.pending.combat_speed",
			"Pending: combat entry and the duration of the +2.5 movement speed effect above Fortitude II are undefined; the effect is disabled.",
			"缺定义：勇气高于II时入战提高2.5点移动速度的持续时间与战斗边界未定义，暂不启用增速。");
	String FRAGMENTS_COMBAT_BOUNDARY = TranslationRegistry.register(
			"item.lobecorp.fragments_from_somewhere_weapon.pending.combat_boundary",
			"Pending: combat entry is undefined; the 10% chance of +40% maximum rationality for 30 seconds below Prudence V is disabled.",
			"缺定义：入战边界未定义；谨慎低于V时入战有10%概率提高40%精神上限30秒的效果暂不启用。");
	String LOVE_AND_HATE_RECOVERY_MAPPING = TranslationRegistry.register(
			"item.lobecorp.in_the_name_of_love_and_hate_weapon.pending.recovery_mapping",
			"Pending: employee targets and soul-channel recovery are undefined. The existing player and soul-recovery mapping is retained temporarily.",
			"缺定义：员工范围与灵魂通道恢复映射未定，暂时保留现有玩家与灵魂恢复映射。");
	String PINK_PREPARATION = TranslationRegistry.register(
			"item.lobecorp.pink_weapon.pending.preparation",
			"Pending: preparation posture and target retention conditions are undefined; ordinary attacks remain enabled without a direction tolerance.",
			"缺定义：准备姿态与目标保持条件未定义，保持普通攻击，不设置方向容差。");
	String STAR_TARGET_AND_THRESHOLDS = TranslationRegistry.register(
			"item.lobecorp.sound_of_a_star_weapon.pending.targets_and_thresholds",
			"Pending: employee faction mapping and equality at 30% and 60% rationality are undefined; the existing hostile filter and thresholds are retained temporarily.",
			"缺定义：员工阵营映射与精神30%、60%的等号边界未定，暂时保留现有敌对筛选与分段判定。");
	String AXE_NEGATIVE_MINING_SPEED = TranslationRegistry.register(
			"item.lobecorp.sanguine_desire_weapon.pending.mining_speed",
			"Pending: the original axe template has negative mining speed; its adaptation is unresolved and no replacement mining speed is assigned.",
			"待适配：旧斧模板的挖掘速度为负值，其适配语义未定，不自行设置替代挖掘速度。");
	String GROUND_SPIKE_TIMING = TranslationRegistry.register(
			"item.lobecorp.paradise_lost_weapon.pending.timing",
			"Pending: the old item timing constants differ from the spike entity's execution. Existing migration timing is retained until confirmed.",
			"待确认：旧物品时机常量与尖刺实体实际执行不一致，当前沿用已有迁移时机。");
	String WORK_ATTRIBUTES = TranslationRegistry.register(
			"item.lobecorp.equipment.pending.work_attributes",
			"Pending: work success and work speed require the work system.",
			"缺依赖：工作成功率与工作速度尚无工作系统消费者，暂不启用对应部分。");
	String HUNTING_DISPLAY = TranslationRegistry.register(
			"item.lobecorp.red_eyes_tachi_weapon.pending.display",
			"Pending: the old hunting display has undefined state branches; the sharpness display is not enabled.",
			"缺定义：原狩猎显示存在未定义状态分支，暂不启用斩味显示。");
	String HITSCAN_TARGET_ORDER = TranslationRegistry.register(
			"item.lobecorp.equipment.pending.hitscan_target_order",
			"Pending: the old entity-first ray differs from the current block-clipped ray and combat target filter.",
			"待确认：旧射线优先查实体，当前沿用方块遮挡与既有战斗目标筛选，两者存在差异。");
}
