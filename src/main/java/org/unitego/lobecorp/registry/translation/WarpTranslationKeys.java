package org.unitego.lobecorp.registry.translation;

public interface WarpTranslationKeys {
	String DESCRIPTION = TranslationRegistry.register("item.lobecorp.warp_anchor.description", "The destination is set. The wishes of accompanying personnel are outside our remit.", "目的地已经确定。同行者的意愿不在受理范围内。");
	String FUEL_REQUIRED = TranslationRegistry.register("item.lobecorp.warp_anchor.fuel_required", "Requires 1 canned Enkephalin.", "需要1罐脑啡肽。");
	String RECORDED = TranslationRegistry.register("item.lobecorp.warp_anchor.recorded", "Destination registered.", "目的地已登记。");
	String CLEARED = TranslationRegistry.register("item.lobecorp.warp_anchor.cleared", "Destination record cleared.", "目的地记录已清除。");
	String NO_DESTINATION = TranslationRegistry.register("item.lobecorp.warp_anchor.no_destination", "No destination registered.", "尚未登记目的地。");
	String UNAVAILABLE = TranslationRegistry.register("item.lobecorp.warp_anchor.unavailable", "Destination unavailable.", "目的地不可用。");
	String RETURN_CLEARED = TranslationRegistry.register("item.lobecorp.warp_anchor.return_cleared", "Return record cleared.", "返记录已清除。");
	String ANCHOR_LOCKED = TranslationRegistry.register("item.lobecorp.warp_anchor.anchor_locked", "The fixed anchor cannot be modified.", "固定锚点不可修改。");
}
