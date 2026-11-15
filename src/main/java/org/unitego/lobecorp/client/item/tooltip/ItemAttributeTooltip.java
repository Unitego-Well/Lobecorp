package org.unitego.lobecorp.client.item.tooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.EgoCurioTranslationKeys;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ItemAttributeTooltip {
	private static final List<MergeRule> RULES = new ArrayList<>(List.of(
			new MergeRule("item.modifiers.mainhand", "item.modifiers.offhand", EgoEquipmentTranslationKeys.MAIN_OFF_HAND),
			new MergeRule(EgoCurioTranslationKeys.MODIFIERS_LEFT_BACK, EgoCurioTranslationKeys.MODIFIERS_RIGHT_BACK, EgoEquipmentTranslationKeys.BACK)));
	private static final List<ISectionAdapter> ADAPTERS = new ArrayList<>(List.of(
			new StandardAdapter("item.modifiers."), new StandardAdapter("curios.modifiers.")));
	private static final Set<String> LINE_KEYS = Set.of("attribute.modifier.equals.0", "neoforge.modifier.plus", "neoforge.modifier.take");

	public static void registerRule(MergeRule rule) {
		RULES.add(rule);
	}

	public static void registerAdapter(ISectionAdapter adapter) {
		ADAPTERS.add(adapter);
	}

	public static List<Component> normalize(List<Component> tooltip) {
		var snapshot = List.copyOf(tooltip);
		var sections = new ArrayList<Section>();
		for (var index = 0; index < snapshot.size(); index++) {
			var candidates = new ArrayList<Section>();
			for (var adapter : ADAPTERS) {
				var section = adapter.read(snapshot, index);
				if (section != null && section.start() == index && section.end() > index + 1 && section.end() <= snapshot.size()) {
					candidates.add(section);
				}
			}
			if (candidates.size() == 1) {
				sections.add(candidates.getFirst());
			}
		}
		var edits = new ArrayList<Edit>();
		var ambiguous = sections.stream().filter(section -> sections.stream().anyMatch(other -> other != section
				&& section.start() < other.end() && other.start() < section.end())).toList();
		sections.removeAll(ambiguous);
		var used = new java.util.HashSet<Integer>();
		for (var rule : RULES) {
			var first = sections.stream().filter(section -> section.id().equals(rule.first())).toList();
			var second = sections.stream().filter(section -> section.id().equals(rule.second())).toList();
			if (first.size() != 1 || second.size() != 1) {
				continue;
			}
			var left = first.getFirst();
			var right = second.getFirst();
			if (left.start() > right.start()) {
				var temporary = left;
				left = right;
				right = temporary;
			}
			if (used.contains(left.start()) || used.contains(right.start()) || left.end() >= right.start()
					|| !snapshot.get(left.start()).getStyle().equals(snapshot.get(right.start()).getStyle())
					|| !snapshot.subList(left.start() + 1, left.end()).equals(snapshot.subList(right.start() + 1, right.end()))) {
				continue;
			}
			used.add(left.start());
			used.add(right.start());
			edits.add(new Edit(left.start(), left.start() + 1, List.of(Component.translatable(rule.titleKey()).setStyle(snapshot.get(left.start()).getStyle()))));
			var removal = snapshot.get(right.start() - 1).equals(Component.empty()) ? right.start() - 1 : right.start();
			edits.add(new Edit(removal, right.end(), List.of()));
		}
		edits.sort(java.util.Comparator.comparingInt(Edit::start).reversed());
		for (var edit : edits) {
			tooltip.subList(edit.start(), edit.end()).clear();
			tooltip.addAll(edit.start(), edit.replacement());
		}
		return List.copyOf(tooltip);
	}

	public interface ISectionAdapter {
		Section read(List<Component> tooltip, int index);
	}

	public record MergeRule(String first, String second, String titleKey) {
	}

	public record Section(String id, int start, int end) {
	}

	private record Edit(int start, int end, List<Component> replacement) {
	}

	private record StandardAdapter(String prefix) implements ISectionAdapter {
		@Override
		public Section read(List<Component> tooltip, int index) {
			var header = tooltip.get(index);
			if (!(header.getContents() instanceof TranslatableContents contents) || !contents.getKey().startsWith(prefix)
					|| contents.getKey().startsWith("curios.modifiers.slots.") || contents.getArgs().length != 0
					|| !header.getSiblings().isEmpty()) {
				return null;
			}
			var end = index + 1;
			while (end < tooltip.size() && !tooltip.get(end).equals(Component.empty())) {
				if (!(tooltip.get(end).getContents() instanceof TranslatableContents line) || !LINE_KEYS.contains(line.getKey())) {
					return null;
				}
				end++;
			}
			return new Section(contents.getKey(), index, end);
		}
	}
}
