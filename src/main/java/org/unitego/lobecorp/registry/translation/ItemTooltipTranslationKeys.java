package org.unitego.lobecorp.registry.translation;

public interface ItemTooltipTranslationKeys {
	String KEY_CATEGORY = TranslationRegistry.register("key.category.lobecorp.item_tooltip",
			"Item tooltip", "物品提示");
	String KEY_EXPAND = TranslationRegistry.register("key.lobecorp.item_tooltip.expand",
			"Expand item details", "展开物品详细");
	String HOLD_FOR_DETAILS = TranslationRegistry.register("tooltip.lobecorp.item.hold_for_details",
			"Hold %s for details", "按住 %s 查看详情");
	String NORMAL_ATTACK_DESCRIPTION = TranslationRegistry.register("tooltip.lobecorp.item.skill.normal_attack",
			"Attack with this weapon.", "使用这把武器发动普通攻击。");
	String AIM_DESCRIPTION = TranslationRegistry.register("tooltip.lobecorp.item.skill.aim",
			"Enter the aiming stance.", "进入瞄准姿态。");
}
