package org.unitego.lobecorp.client.item.tooltip;

import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.neoforged.neoforge.common.util.AttributeUtil;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

public class ItemAttributeTooltip implements Consumer<Component> {

	private static final Map<String, EquipmentSlotGroup> EQUIPMENT_HEADERS = equipmentHeaders();
	private static final Map<EquipmentSlotGroup, Set<String>> EQUIPMENT_SLOTS = equipmentSlots();

	private final List<Component> lines = new ArrayList<>();
	private final Map<Component, AttributeValue> values = new IdentityHashMap<>();

	public static Multimap<Holder<Attribute>, AttributeModifier> displayModifiers(
			Multimap<Holder<Attribute>, AttributeModifier> modifiers) {
		var aliases = new IdentityHashMap<Holder<Attribute>, Holder<Attribute>>();
		addAttackAlias(modifiers, aliases, Attributes.ATTACK_DAMAGE,
				HandAttackAttributeUtil.damageAttribute(InteractionHand.MAIN_HAND),
				HandAttackAttributeUtil.damageAttribute(InteractionHand.OFF_HAND));
		addAttackAlias(modifiers, aliases, Attributes.ATTACK_SPEED,
				HandAttackAttributeUtil.speedAttribute(InteractionHand.MAIN_HAND),
				HandAttackAttributeUtil.speedAttribute(InteractionHand.OFF_HAND));
		if (aliases.isEmpty()) {
			return modifiers;
		}

		var display = LinkedListMultimap.<Holder<Attribute>, AttributeModifier>create();
		modifiers.forEach((attribute, modifier) -> display.put(aliases.getOrDefault(attribute, attribute), modifier));
		return display;
	}

	private static void addAttackAlias(Multimap<Holder<Attribute>, AttributeModifier> modifiers,
	                                   Map<Holder<Attribute>, Holder<Attribute>> aliases,
	                                   Holder<Attribute> vanilla, Holder<Attribute> main, Holder<Attribute> off) {
		var baseId = vanilla.value().getBaseId();
		Holder<Attribute> hand = null;
		for (var attribute : modifiers.keySet()) {
			var type = attribute.value();
			if (type == vanilla.value()) {
				return;
			}
			if (main.isBound() && type == main.value() || off.isBound() && type == off.value()) {
				if (hand != null) {
					return;
				}
				hand = attribute;
			}
		}
		if (hand == null) {
			return;
		}

		if (modifiers.get(hand).stream().anyMatch(modifier -> modifier.operation() == Operation.ADD_VALUE
				&& modifier.id().equals(baseId))) {
			aliases.put(hand, vanilla);
		}
	}

	private static Map<String, EquipmentSlotGroup> equipmentHeaders() {
		var headers = new HashMap<String, EquipmentSlotGroup>();
		for (var group : EquipmentSlotGroup.values()) {
			headers.put("item.modifiers." + group.getSerializedName(), group);
		}
		return headers;
	}

	private static Map<EquipmentSlotGroup, Set<String>> equipmentSlots() {
		var groups = new EnumMap<EquipmentSlotGroup, Set<String>>(EquipmentSlotGroup.class);
		for (var group : EquipmentSlotGroup.values()) {
			var slots = new LinkedHashSet<String>();
			for (var slot : EquipmentSlot.values()) {
				if (group.test(slot)) {
					slots.add(EgoEquipmentTranslationKeys.slotName(slot));
				}
			}
			groups.put(group, Collections.unmodifiableSet(slots));
		}
		return groups;
	}

	private static Set<String> slotNames(String key, @Nullable EquipmentSlotGroup equipment) {
		if (equipment != null) {
			return EQUIPMENT_SLOTS.get(equipment);
		}

		if (key.startsWith(EgoCurioSlots.MODIFIER_TRANSLATION_PREFIX)) {
			return Set.of(EgoCurioSlots.IDENTIFIER_TRANSLATION_PREFIX
					+ key.substring(EgoCurioSlots.MODIFIER_TRANSLATION_PREFIX.length()));
		}

		return Set.of();
	}

	private static Component combinedHeader(Set<String> slots, Component header) {
		if (slots.equals(EQUIPMENT_SLOTS.get(EquipmentSlotGroup.HAND))) {
			return Component.translatable(EgoEquipmentTranslationKeys.MAIN_OFF_HAND).withStyle(header.getStyle());
		}

		var names = slots.stream().map(Component::translatable).toList();
		return Component.translatable(EgoEquipmentTranslationKeys.WHEN_IN_SLOTS,
						ComponentUtils.formatList(names, Component.translatable(EgoEquipmentTranslationKeys.SLOT_SEPARATOR)))
				.withStyle(header.getStyle());
	}

	private static boolean isDetail(Component line) {
		return line.getContents() instanceof PlainTextContents.LiteralContents(var text) && " ┇ ".equals(text);
	}

	private static Component renameAttribute(Component line, String originalName, String displayName) {
		var result = line.copy();
		if (line.getContents() instanceof TranslatableContents translation) {
			var arguments = translation.getArgs().clone();
			for (int index = 0; index < arguments.length; index++) {
				if (arguments[index] instanceof Component component) {
					arguments[index] = renameAttribute(component, originalName, displayName);
				}
			}
			boolean rename = translation.getKey().equals(originalName);
			result = Component.translatableWithFallback(rename ? displayName : translation.getKey(),
					rename ? null : translation.getFallback(), arguments).withStyle(line.getStyle());
		}

		result.getSiblings().clear();
		for (var sibling : line.getSiblings()) {
			result.append(renameAttribute(sibling, originalName, displayName));
		}
		return result;
	}

	public Context context(AttributeTooltipContext source) {
		return new Context(this, source, Map.of());
	}

	@Override
	public void accept(Component line) {
		lines.add(line);
	}

	public void appendTo(Consumer<Component> out) {
		var sections = sections();
		Map<Set<String>, Section> originalSections = new HashMap<>();
		Map<RowKey, List<Section>> matches = new LinkedHashMap<>();
		for (var section : sections) {
			originalSections.putIfAbsent(section.slots(), section);
			for (var row : section.rows()) {
				matches.computeIfAbsent(row.key(), _ -> new ArrayList<>()).add(section);
			}
		}

		Map<Section, Map<Set<String>, List<Component>>> insertions = new IdentityHashMap<>();
		var mergedRows = new HashSet<RowKey>();
		for (var entry : matches.entrySet()) {
			var sources = entry.getValue();
			if (sources.size() < 2) {
				continue;
			}

			var slots = new LinkedHashSet<String>();
			int slotCount = 0;
			for (var source : sources) {
				slotCount += source.slots().size();
				slots.addAll(source.slots());
			}
			if (slots.size() != slotCount) {
				continue;
			}

			var row = entry.getKey();
			var anchor = originalSections.getOrDefault(slots, sources.getFirst());
			insertions.computeIfAbsent(anchor, _ -> new LinkedHashMap<>())
					.computeIfAbsent(slots, _ -> new ArrayList<>()).addAll(row.lines());
			mergedRows.add(row);
		}

		int cursor = 0;
		for (var section : sections) {
			int start = section.start();
			boolean separated = start > cursor && lines.get(start - 1).equals(Component.empty());
			lines.subList(cursor, separated ? start - 1 : start).forEach(out);
			var header = lines.get(start);
			var remaining = new ArrayList<Component>();
			for (var row : section.rows()) {
				if (!mergedRows.contains(row.key())) {
					remaining.addAll(lines.subList(row.start(), row.end()));
				}
			}

			var groups = insertions.get(section);
			var additions = groups == null ? null : groups.remove(section.slots());
			if (additions != null) {
				remaining.addAll(additions);
			}
			if (!remaining.isEmpty()) {
				if (separated) {
					out.accept(lines.get(start - 1));
				}
				out.accept(section.equipment() == EquipmentSlotGroup.HAND ? combinedHeader(section.slots(), header) : header);
				remaining.forEach(out);
			}
			if (groups != null) {
				groups.forEach((slots, rows) -> {
					out.accept(Component.empty());
					out.accept(combinedHeader(slots, header));
					rows.forEach(out);
				});
			}
			cursor = section.end();
		}
		lines.subList(cursor, lines.size()).forEach(out);
	}

	private List<Section> sections() {
		var sections = new ArrayList<Section>();
		var headings = new HashMap<String, Integer>();
		for (int index = 0; index < lines.size(); index++) {
			var header = lines.get(index);
			if (!(header.getContents() instanceof TranslatableContents title) || title.getArgs().length != 0
					|| !header.getSiblings().isEmpty()) {
				continue;
			}

			var key = title.getKey();
			var equipment = EQUIPMENT_HEADERS.get(key);
			var slots = slotNames(key, equipment);
			if (slots.isEmpty()) {
				continue;
			}

			headings.merge(key, 1, Integer::sum);
			var rows = new ArrayList<Row>();
			int end = index + 1;
			while (end < lines.size() && !lines.get(end).equals(Component.empty())) {
				int rowEnd = end + 1;
				while (rowEnd < lines.size() && isDetail(lines.get(rowEnd))) {
					rowEnd++;
				}
				var row = rowKey(end, rowEnd, equipment);
				if (row == null) {
					break;
				}
				rows.add(new Row(end, rowEnd, row));
				end = rowEnd;
			}
			if (!rows.isEmpty() && (end == lines.size() || lines.get(end).equals(Component.empty()))) {
				sections.add(new Section(key, equipment, slots, index, end, rows));
			}
		}

		sections.removeIf(section -> headings.get(section.key()) > 1);
		return sections;
	}

	private @Nullable RowKey rowKey(int start, int end, @Nullable EquipmentSlotGroup equipment) {
		var hand = switch (equipment) {
			case MAINHAND -> InteractionHand.MAIN_HAND;
			case OFFHAND -> InteractionHand.OFF_HAND;
			case null, default -> null;
		};
		var data = new ArrayList<AttributeValue>(end - start);
		var text = new ArrayList<Component>(end - start);
		for (int index = start; index < end; index++) {
			var line = lines.get(index);
			var value = rowValue(line);
			if (value == null) {
				return null;
			}

			var attribute = value.attribute();
			if (hand != null) {
				var damage = HandAttackAttributeUtil.damageAttribute(hand);
				var speed = HandAttackAttributeUtil.speedAttribute(hand);
				if (damage.isBound() && attribute == damage.value()) {
					line = renameAttribute(line, attribute.getDescriptionId(), Attributes.ATTACK_DAMAGE.value().getDescriptionId());
					value = value.withAttribute(HandAttackAttributeUtil.damageAttribute(InteractionHand.MAIN_HAND).value());
				} else if (speed.isBound() && attribute == speed.value()) {
					line = renameAttribute(line, attribute.getDescriptionId(), Attributes.ATTACK_SPEED.value().getDescriptionId());
					value = value.withAttribute(HandAttackAttributeUtil.speedAttribute(InteractionHand.MAIN_HAND).value());
				}
			}
			data.add(value);
			text.add(line);
		}
		return new RowKey(data, text);
	}

	private @Nullable AttributeValue rowValue(Component line) {
		var value = values.get(line);
		if (value == null && (isDetail(line) || line.getContents() instanceof PlainTextContents.LiteralContents(
				var text
		)
				&& " ".equals(text)) && line.getSiblings().size() == 1) {
			return values.get(line.getSiblings().getFirst());
		}
		return value;
	}

	public static class Context implements AttributeTooltipContext {

		private final ItemAttributeTooltip tooltip;
		private final AttributeTooltipContext source;
		private final Map<Attribute, List<AttributeModifier>> sourceModifiers;

		private Context(ItemAttributeTooltip tooltip, AttributeTooltipContext source,
		                Map<Attribute, List<AttributeModifier>> sourceModifiers) {
			this.tooltip = tooltip;
			this.source = source;
			this.sourceModifiers = sourceModifiers;
		}

		public Context withSource(AttributeTooltipContext context) {
			return new Context(tooltip, context, sourceModifiers);
		}

		public Context forModifiers(Multimap<Holder<Attribute>, AttributeModifier> modifiers) {
			Map<Attribute, List<AttributeModifier>> snapshot = new IdentityHashMap<>();
			modifiers.asMap().forEach((attribute, entries) -> snapshot.put(attribute.value(), List.copyOf(entries)));
			return new Context(tooltip, source, snapshot);
		}

		public void trackModifier(Component line, Attribute attribute, AttributeModifier modifier) {
			List<ModifierValue> originals = List.of();
			if (modifier.id().equals(AttributeUtil.FAKE_MERGED_ID)) {
				originals = sourceModifiers.getOrDefault(attribute, List.of()).stream()
						.filter(candidate -> candidate.operation() == modifier.operation() && candidate.amount() != 0
								&& !Objects.equals(candidate.id(), attribute.getBaseId()))
						.map(ModifierValue::of).toList();
				if (originals.size() == 1) {
					originals = List.of();
				}
			}
			tooltip.values.put(line, new AttributeValue(attribute, modifier.operation(), modifier.amount(), 0, originals));
		}

		public void trackBase(Component line, Attribute attribute, double value, double entityBase, boolean merged) {
			var originals = sourceModifiers.getOrDefault(attribute, List.of()).stream()
					.filter(candidate -> merged || Objects.equals(candidate.id(), attribute.getBaseId()))
					.map(ModifierValue::of).toList();
			tooltip.values.put(line, new AttributeValue(attribute, null, value, entityBase, originals));
		}

		@Override
		public @Nullable Provider registries() {
			return source.registries();
		}

		@Override
		public float tickRate() {
			return source.tickRate();
		}

		@Override
		public @Nullable MapItemSavedData mapData(@NonNull MapId id) {
			return source.mapData(id);
		}

		@Override
		public @Nullable Level level() {
			return source.level();
		}

		@Override
		public boolean isPeaceful() {
			return source.isPeaceful();
		}

		@Override
		public @Nullable Player player() {
			return source.player();
		}

		@Override
		public @NonNull TooltipDisplay tooltipDisplay() {
			return source.tooltipDisplay();
		}

		@Override
		public @NonNull TooltipFlag flag() {
			return source.flag();
		}
	}

	private record ModifierValue(Operation operation, double amount) {
		private static ModifierValue of(AttributeModifier modifier) {
			return new ModifierValue(modifier.operation(), modifier.amount());
		}
	}

	private record AttributeValue(Attribute attribute, @Nullable Operation operation, double amount, double entityBase,
	                              List<ModifierValue> sourceModifiers) {
		private AttributeValue withAttribute(Attribute replacement) {
			return new AttributeValue(replacement, operation, amount, entityBase, sourceModifiers);
		}
	}

	private record RowKey(List<AttributeValue> values, List<Component> lines) {
	}

	private record Row(int start, int end, RowKey key) {
	}

	private record Section(String key, @Nullable EquipmentSlotGroup equipment, Set<String> slots, int start, int end,
	                       List<Row> rows) {
	}
}
