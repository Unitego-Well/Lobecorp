package org.unitego.lobecorp.registry.translation;

public interface ContainmentTranslationKeys {
	String AIRLOCK_SELECTED = TranslationRegistry.register("containment.lobecorp.airlock_selected",
			"First airlock door selected.", "已选定第一扇气闸门。");
	String AIRLOCK_LINKED = TranslationRegistry.register("containment.lobecorp.airlock_linked",
			"Airlock doors paired.", "双门气闸已配对。");
	String AIRLOCK_UNLINKED = TranslationRegistry.register("containment.lobecorp.airlock_unlinked",
			"Airlock pairing removed.", "双门气闸已解除配对。");
	String AIRLOCK_DENIED = TranslationRegistry.register("containment.lobecorp.airlock_denied",
			"Select two unpaired doors in the same unit. Close at least one door first.",
			"请选择同一收容单元内两扇未配对的门，并先关闭至少一扇门。");
	String AIRLOCK_BLOCKED = TranslationRegistry.register("containment.lobecorp.airlock_blocked",
			"The other airlock door must be loaded and closed.", "气闸另一扇门必须已加载且关闭。");
	String ALARM_LINKED = TranslationRegistry.register("containment.lobecorp.alarm_linked",
			"Alarm lamp linked to the unit.", "警报灯已绑定到收容单元。");
	String MELTDOWN_COUNTDOWN = TranslationRegistry.register("containment.lobecorp.meltdown_countdown",
			"Meltdown: %s s remaining", "融毁告警：剩余 %s 秒");
	String CORE_EXTRACTION = TranslationRegistry.register("containment.lobecorp.core_extraction", "Core Extraction", "核心提取");
	String CORE_EXTRACTION_PLACEHOLDER = TranslationRegistry.register("containment.lobecorp.core_extraction.placeholder",
			"Core extraction is not available yet.", "核心提取功能尚未开放。");
	String VISITOR_APPROVAL = TranslationRegistry.register("containment.lobecorp.visitor_approval", "Visitor Approval", "造访审批");
	String VISITOR_APPROVAL_PLACEHOLDER = TranslationRegistry.register("containment.lobecorp.visitor_approval.placeholder",
			"Visitor approval is not available yet.", "造访审批功能尚未开放。");
	String SPECIAL_ARCHIVE = TranslationRegistry.register("containment.lobecorp.special_archive", "Special Archive", "特殊档案");
	String MEMORY_PLACEHOLDER = TranslationRegistry.register("containment.lobecorp.special_archive.memory",
			"Memories are not available yet.", "回忆档案尚未开放。");
	String MIRROR_PLACEHOLDER = TranslationRegistry.register("containment.lobecorp.special_archive.mirror",
			"Mirror World challenges are not available yet.", "镜世界挑战尚未开放。");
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
