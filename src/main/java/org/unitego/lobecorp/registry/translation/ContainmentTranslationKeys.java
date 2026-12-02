package org.unitego.lobecorp.registry.translation;

public interface ContainmentTranslationKeys {
	String EGG_DEFINITION = TranslationRegistry.register("item.lobecorp.dormant_egg.definition", "Specimen: %s", "标本：%s");
	String EGG_RELOCATED = TranslationRegistry.register("item.lobecorp.dormant_egg.relocated", "Sealed for relocation", "已封存迁移");
	String EGG_RETURN = TranslationRegistry.register("item.lobecorp.dormant_egg.return", "Return to its containment core", "带回原收容核心");
	String AWAKEN_DENIED = TranslationRegistry.register("containment.lobecorp.awaken_denied",
			"Awakening unavailable. Check the egg, catalyst, room, and facility capacity.", "无法唤醒。请检查休眠卵、触媒、房间和设施容量。");
	String RELOCATION_DENIED = TranslationRegistry.register("containment.lobecorp.relocation_denied",
			"Relocation requires a contained specimen and a facility on standby.", "迁移需要标本处于收容状态、设施处于待命。");
	String LINK_SOURCE = TranslationRegistry.register("containment.lobecorp.link_source",
			"Core selected. Use on a door, station, or another core.", "已选定核心，再对隔离门、设施站点或另一核心使用。");
	String LINK_STATION = TranslationRegistry.register("containment.lobecorp.link_station",
			"Facility station linked.", "设施站点已绑定。");
	String LINK_FACILITY = TranslationRegistry.register("containment.lobecorp.link_facility",
			"Core joined the selected facility.", "核心已并入选定设施。");
	String LINK_DOOR_DENIED = TranslationRegistry.register("containment.lobecorp.link_door_denied",
			"Door is out of range or controlled by another core.", "隔离门超出范围，或已由另一核心控制。");
	String LINK_SUCCEEDED = TranslationRegistry.register("containment.lobecorp.link_succeeded", "Airtight door linked.", "气密隔离门已绑定。");
	String LINK_DENIED = TranslationRegistry.register("containment.lobecorp.link_denied",
			"Select a nearby containment core in this dimension.", "请选取当前维度内附近的收容核心。");
}
