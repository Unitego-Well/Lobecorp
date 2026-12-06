package org.unitego.lobecorp.client.containment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Entry;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Fact;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Value;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentRequirementTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcItems;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SequencedMap;
import java.util.LinkedHashMap;

public class ContainmentStationPresentation {
	public static List<Entry> ordered(List<Entry> entries) {
		SequencedMap<Integer, List<Entry>> groups = new LinkedHashMap<>();
		for (var entry : entries) {
			groups.computeIfAbsent(entry.group(), _ -> new ArrayList<>()).add(entry);
		}

		var order = Comparator.comparing(Entry::fact);
		groups.values().forEach(group -> group.sort(order));
		return groups.values().stream()
				.sorted(Comparator.<List<Entry>, Boolean>comparing(group -> group.getFirst().group() != 0)
						.thenComparing(group -> group.getFirst().fact())
						.thenComparing(group -> text(group.getFirst()).getString(), String.CASE_INSENSITIVE_ORDER))
				.flatMap(List::stream).toList();
	}

	public static Component text(Entry entry) {
		if (entry.fact() == Fact.SPECIES || entry.fact() == Fact.ARCHIVE_ENTRY) {
			return (Component) argument(entry.values().getFirst());
		}

		String key = switch (entry.fact()) {
			case UNIT_NUMBER -> ContainmentUiTranslationKeys.UNIT_NUMBER;
			case NO_SPECIMEN -> ContainmentUiTranslationKeys.NO_SPECIMEN;
			case MONITOR -> ContainmentUiTranslationKeys.MONITOR;
			case QLIPHOTH -> ContainmentUiTranslationKeys.QLIPHOTH;
			case MELTDOWN -> ContainmentTranslationKeys.MELTDOWN_COUNTDOWN;
			case NO_SHIFT -> ContainmentUiTranslationKeys.NO_SHIFT;
			case BORROW_TOOL -> LcItems.BORROWED_ABNORMALITY_TOOL.get().getDescriptionId();
			case RESERVE -> ContainmentUiTranslationKeys.RESERVE;
			case EMPLOYEE_ASSIGN -> ContainmentUiTranslationKeys.EMPLOYEE_ASSIGN;
			case ENERGY -> ContainmentUiTranslationKeys.ENERGY;
			case THREE_BIRDS_ACTIVE -> ContainmentUiTranslationKeys.THREE_BIRDS_ACTIVE;
			case EMPLOYEE_HIRE -> ContainmentUiTranslationKeys.EMPLOYEE_HIRE;
			case EXCHANGE_EMERALDS -> ContainmentUiTranslationKeys.EXCHANGE_EMERALDS;
			case EXCHANGE_TRACE -> ContainmentUiTranslationKeys.EXCHANGE_TRACE;
			case VISIT_DISGUISE -> ContainmentUiTranslationKeys.VISIT_DISGUISE;
			case VISIT_APPROVE -> ContainmentUiTranslationKeys.VISIT_APPROVE;
			case VISIT_REJECT -> ContainmentUiTranslationKeys.VISIT_REJECT;
			case ORDEAL_LEVEL -> ContainmentUiTranslationKeys.ORDEAL_LEVEL;
			case ORDEAL_ACTIVE -> ContainmentUiTranslationKeys.ORDEAL_ACTIVE;
			case ORDEAL_ENDED -> ContainmentUiTranslationKeys.ORDEAL_ENDED;
			case SHIFT -> ContainmentUiTranslationKeys.SHIFT;
			case SETTLE_SHIFT -> ContainmentUiTranslationKeys.SETTLE_SHIFT;
			case STOP_SHIFT -> ContainmentUiTranslationKeys.STOP_SHIFT;
			case START_SHIFT -> ContainmentUiTranslationKeys.START_SHIFT;
			case TRAIN -> ContainmentUiTranslationKeys.TRAIN;
			case RESEARCH_POINTS -> ContainmentUiTranslationKeys.RESEARCH_POINTS;
			case UNLOCK -> ContainmentUiTranslationKeys.UNLOCK;
			case EXTRACTION_EMPTY -> ContainmentUiTranslationKeys.EXTRACTION_EMPTY;
			case EXTRACTION_START -> ContainmentUiTranslationKeys.EXTRACTION_START;
			case EXTRACTION_CLAIM -> ContainmentUiTranslationKeys.EXTRACTION_CLAIM;
			case ARCHIVE_ACTIVE -> ContainmentUiTranslationKeys.ARCHIVE_ACTIVE;
			case ARCHIVE_MEMORY -> ContainmentUiTranslationKeys.ARCHIVE_MEMORY;
			case ARCHIVE_NO_HISTORY -> ContainmentUiTranslationKeys.ARCHIVE_NO_HISTORY;
			case ARCHIVE_TRACE -> ContainmentUiTranslationKeys.ARCHIVE_TRACE;
			case ARCHIVE_MIRROR -> ContainmentUiTranslationKeys.ARCHIVE_MIRROR;
			case RECIPE -> ContainmentUiTranslationKeys.RECIPE;
			case MATERIAL -> ContainmentUiTranslationKeys.MATERIAL;
			case NO_BLUEPRINTS -> ContainmentUiTranslationKeys.NO_BLUEPRINTS;
			case SPECIES, ARCHIVE_ENTRY -> throw new IllegalStateException("Expected a disclosed station text");
		};
		return Component.translatable(key, entry.values().stream().map(ContainmentStationPresentation::argument).toArray());
	}

	private static Object argument(Value value) {
		return switch (value) {
			case Value.Amount amount -> amount.value();
			case Value.Unit unit -> unit.id().toString();
			case Value.DisclosedText text -> Component.translatable(text.key());
			case Value.UnknownSpecimen ignored -> Component.translatable(ContainmentUiTranslationKeys.UNKNOWN);
			case Value.EmployeeName employee -> employee.customName();
			case Value.UnnamedEmployee ignored -> Component.translatable("entity.lobecorp.facility_employee");
			case Value.Work work -> Component.translatable(ContainmentUiTranslationKeys.workType(work.type()));
			case Value.State state -> Component.translatable(switch (state.state()) {
				case CONTAINED -> ContainmentUiTranslationKeys.CONTAINED;
				case BREACHED -> ContainmentUiTranslationKeys.BREACHED;
				case REVIVING -> ContainmentUiTranslationKeys.REVIVING;
				case RELOCATING -> ContainmentUiTranslationKeys.RELOCATING;
				case DORMANT_EGG, WILD_ACTIVE, WILD_EGG_SHELL -> ContainmentUiTranslationKeys.DORMANT;
			});
			case Value.Virtue virtue -> Component.translatable(switch (virtue.type()) {
				case FORTITUDE -> EquipmentRequirementTranslationKeys.FORTITUDE;
				case PRUDENCE -> EquipmentRequirementTranslationKeys.PRUDENCE;
				case TEMPERANCE -> EquipmentRequirementTranslationKeys.TEMPERANCE;
				case JUSTICE -> EquipmentRequirementTranslationKeys.JUSTICE;
			});
			case Value.Item item -> new ItemStack(BuiltInRegistries.ITEM.getValue(item.id())).getHoverName();
		};
	}
}
