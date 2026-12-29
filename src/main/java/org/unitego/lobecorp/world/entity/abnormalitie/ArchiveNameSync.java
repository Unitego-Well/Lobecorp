package org.unitego.lobecorp.world.entity.abnormalitie;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class ArchiveNameSync {
	// 追踪关系按连接和实体实例区分，重连后即使 UUID 相同也要重新发基线。
	private static final Map<ServerPlayer, Map<StandInAbnormalityEntity, String>> SENT = new IdentityHashMap<>();

	static void track(ServerPlayer viewer, StandInAbnormalityEntity subject) {
		var name = subject.archiveNameFor(viewer);
		SENT.computeIfAbsent(viewer, _ -> new IdentityHashMap<>()).put(subject, name);
		subject.sendArchiveName(viewer, Component.translatable(name));
	}

	static void untrack(ServerPlayer viewer, StandInAbnormalityEntity subject) {
		var tracked = SENT.get(viewer);
		if (tracked == null) return;

		tracked.remove(subject);
		if (tracked.isEmpty()) {
			SENT.remove(viewer);
		}
	}

	@SubscribeEvent
	public static void refresh(ServerTickEvent.Post event) {
		// 实体可能在模拟距离外，仍需对追踪者撤回过期权限。
		SENT.entrySet().removeIf(entry -> {
			var viewer = entry.getKey();
			var tracked = entry.getValue();
			if (viewer.isRemoved()) return true;

			tracked.entrySet().removeIf(pair -> !refreshViewer(viewer, pair));
			return tracked.isEmpty();
		});
	}

	private static boolean refreshViewer(ServerPlayer viewer, Map.Entry<StandInAbnormalityEntity, String> pair) {
		var subject = pair.getKey();
		if (subject.isRemoved() || viewer.level() != subject.level()) return false;

		var name = subject.archiveNameFor(viewer);
		if (!name.equals(pair.getValue())) {
			subject.sendArchiveName(viewer, Component.translatable(name));
			pair.setValue(name);
		}
		return true;
	}

	@SubscribeEvent
	public static void clear(ServerStoppedEvent event) {
		SENT.clear();
	}

	static String name(AbnormalityDefinition definition, Optional<Set<Identifier>> unlocked) {
		if (unlocked.isEmpty()) return ContainmentUiTranslationKeys.UNKNOWN;
		for (var stage : definition.researchStages()) {
			if (!unlocked.get().contains(stage.id())) continue;
			var names = stage.archiveEntries().get(AbnormalityDefinition.ArchiveSection.NAME);
			if (names != null && !names.isEmpty()) return names.getFirst();
		}
		return definition.appearance().filter(id -> id.getNamespace().equals("minecraft"))
				.flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional)
				.map(type -> type.getDescriptionId()).orElse(ContainmentUiTranslationKeys.UNKNOWN);
	}
}
