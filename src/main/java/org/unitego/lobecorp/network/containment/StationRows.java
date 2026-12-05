package org.unitego.lobecorp.network.containment;

import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.containment.room.FacilityArchives;
import org.unitego.lobecorp.world.encounter.archive.ArchiveEncounter.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Row;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentRequirementTranslationKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Tab;
import org.unitego.lobecorp.world.containment.room.FacilityStations;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

class StationRows {
	static final int REFRESH = 0;
	static final int PREVIOUS = -1;
	static final int NEXT = -2;
	private static final int PAGE_SIZE = 32;
	private final List<Row> rows = new ArrayList<>();
	private final List<BiPredicate<ServerPlayer, Long>> actions = new ArrayList<>();
	private boolean denied;

	static StationRows create(ServerPlayer player, BlockPos position, FacilityStations.View view, @Nullable UUID specimenId,
	                          Tab tab, long gameTime, boolean denied) {
		var result = new StationRows();
		result.denied = denied;

		switch (view.kind()) {
			case TERMINAL -> result.terminal(player, position, view, specimenId, gameTime);
			case CONTROL_CONSOLE -> {
				if (tab == Tab.EXTRACTION) {
					result.extraction(position, view.facility());
				} else {
					result.control(player, position, view.facility(), gameTime);
				}
			}
			case RESEARCH_BENCH -> result.bench(position, view.facility());
			case SPECIAL_ARCHIVE -> result.specialArchive(position, view.facility());
		}
		return result;
	}

	private void extraction(BlockPos position, FacilitySavedData.Facility facility) {
		text(ContainmentUiTranslationKeys.ENERGY, facility.settledEnergy());
		var choices = facility.extractionChoices();
		if (choices.isEmpty()) {
			if (LcAbnormalities.definitionKeys().isEmpty()) {
				text(ContainmentUiTranslationKeys.EXTRACTION_EMPTY);
			} else {
				button(ContainmentUiTranslationKeys.EXTRACTION_START, false,
						(actor, ignored) -> FacilityStations.startExtraction(actor, position), ContainmentConfig.EXTRACTION_COST.get());
			}
			return;
		}
		long revision = facility.extractionRevision();
		for (int index = 0; index < choices.size(); index++) {
			var species = choices.get(index);
			int choice = index;
			if (LcRegistries.ABNORMALITY.getValue(species.identifier()) != null) {
				button(ContainmentUiTranslationKeys.EXTRACTION_CLAIM, false,
						(actor, ignored) -> FacilityStations.claimExtraction(actor, position, choice, revision),
						index + 1, name(facility, species));
			}
		}
	}

	int page(int requested) {
		return Math.clamp(requested, 0, Math.max(0, rows.size() - 1) / PAGE_SIZE);
	}

	List<Row> rows(int page) {
		int start = page * PAGE_SIZE;
		int end = Math.min(rows.size(), start + PAGE_SIZE);
		var result = new ArrayList<Row>();
		if (denied) {
			result.add(new Row(Component.translatable(ContainmentUiTranslationKeys.DENIED), 0, false));
		}
		if (page > 0) {
			result.add(new Row(Component.translatable(ContainmentUiTranslationKeys.PREVIOUS), PREVIOUS, false));
		}
		if (end < rows.size()) {
			result.add(new Row(Component.translatable(ContainmentUiTranslationKeys.NEXT), NEXT, false));
		}
		result.addAll(rows.subList(start, end));
		return List.copyOf(result);
	}

	@Nullable BiPredicate<ServerPlayer, Long> action(int page, int id) {
		return id > 0 && id <= actions.size() && rows(page).stream().anyMatch(row -> row.action() == id)
				? actions.get(id - 1) : null;
	}

	private void terminal(ServerPlayer player, BlockPos position, FacilityStations.View view, @Nullable UUID specimenId, long gameTime) {
		var specimen = specimenId == null ? null : view.facility().specimens().get(specimenId);
		text(ContainmentUiTranslationKeys.UNIT_NUMBER, view.unitId().toString());
		if (specimen == null) {
			text(ContainmentUiTranslationKeys.NO_SPECIMEN);
			return;
		}

		text(ContainmentUiTranslationKeys.MONITOR, name(view.facility(), specimen.definition()), state(specimen.state()));
		text(ContainmentUiTranslationKeys.QLIPHOTH, specimen.qliphoth());
		meltdown(specimen, gameTime);
		if (!view.facility().shiftActive()) {
			text(ContainmentUiTranslationKeys.NO_SHIFT);
		} else if (specimen.state() == SpecimenState.CONTAINED) {
			var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
			if (definition != null && definition.toolBehavior().isPresent()) {
				button(LcItems.BORROWED_ABNORMALITY_TOOL.get().getDescriptionId(), false,
						(actor, ignored) -> FacilityStations.useTool(actor, position, specimenId));
			} else {
				for (var type : WorkType.values()) {
					button(ContainmentUiTranslationKeys.RESERVE, false, (actor, ignored) ->
							FacilityStations.queue(actor, position, type), Component.translatable(ContainmentUiTranslationKeys.workType(type)));
				}
				for (var employee : FacilityStations.availableEmployees(player, position, view.facilityId())) {
					var employeeId = employee.getUUID();
					for (var type : WorkType.values()) {
						button(ContainmentUiTranslationKeys.EMPLOYEE_ASSIGN, false, (actor, ignored) ->
										FacilityStations.assignEmployee(actor, position, employeeId, type),
								employee.getDisplayName(), Component.translatable(ContainmentUiTranslationKeys.workType(type)));
					}
				}
			}
		}

		archive(position, view.facility(), specimen.definition());
	}

	private void control(ServerPlayer player, BlockPos position, FacilitySavedData.Facility facility, long gameTime) {
		text(ContainmentUiTranslationKeys.ENERGY, facility.settledEnergy());
		facility.threeBirds().ifPresent(event -> text(ContainmentUiTranslationKeys.THREE_BIRDS_ACTIVE, event.remaining()));
		button(ContainmentUiTranslationKeys.EMPLOYEE_HIRE, false, (actor, ignored) -> FacilityStations.hireEmployee(actor, position));
		button(ContainmentUiTranslationKeys.EXCHANGE_EMERALDS, false, (actor, ignored) -> FacilityStations.exchange(actor, position, false));
		button(ContainmentUiTranslationKeys.EXCHANGE_TRACE, false, (actor, ignored) -> FacilityStations.exchange(actor, position, true));
		facility.intake().visit().ifPresent(visit -> {
			text(ContainmentUiTranslationKeys.VISIT_DISGUISE);
			button(ContainmentUiTranslationKeys.VISIT_APPROVE, false, (actor, ignored) ->
					FacilityStations.decideVisit(actor, position, visit.id(), true));
			button(ContainmentUiTranslationKeys.VISIT_REJECT, false, (actor, ignored) ->
					FacilityStations.decideVisit(actor, position, visit.id(), false));
		});
		if (facility.shiftActive() && ContainmentConfig.ENABLE_MELTDOWN_ORDEALS.get()) {
			text(ContainmentUiTranslationKeys.ORDEAL_LEVEL, facility.meltdownLevel(),
					ContainmentConfig.ORDEAL_MELTDOWN_THRESHOLD.get());
			if (facility.activeOrdealId().isPresent()) {
				text(ContainmentUiTranslationKeys.ORDEAL_ACTIVE);
			} else if (facility.ordealTriggeredInShift()) {
				text(ContainmentUiTranslationKeys.ORDEAL_ENDED);
			}
		}
		if (facility.shiftActive()) {
			text(ContainmentUiTranslationKeys.SHIFT, facility.pendingShiftEnergy(), facility.energyTarget());
			if (facility.pendingShiftEnergy() >= facility.energyTarget()) {
				button(ContainmentUiTranslationKeys.SETTLE_SHIFT, false, (actor, _) -> FacilityStations.settleShift(actor, position));
			}
			button(ContainmentUiTranslationKeys.STOP_SHIFT, false, (actor, _) -> FacilityStations.terminateShift(actor, position));
		} else {
			button(ContainmentUiTranslationKeys.START_SHIFT, true, (actor, target) ->
					FacilityStations.beginShift(actor, position, target));
		}

		for (var virtue : VirtueType.values()) {
			double points = Virtues.basePoints(player, virtue);
			button(ContainmentUiTranslationKeys.TRAIN, false, (actor, _) -> FacilityStations.train(actor, position, virtue),
					Component.translatable(virtue(virtue)), Math.round(points), FacilityStations.trainingCost(points));
		}

		var species = new LinkedHashSet<>(facility.researchEntries().keySet());
		for (var entry : facility.specimens().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
			var specimen = entry.getValue();
			text(ContainmentUiTranslationKeys.MONITOR, name(facility, specimen.definition()), state(specimen.state()));
			meltdown(specimen, gameTime);
			species.add(specimen.definition());
		}

		for (var definition : species.stream().sorted(Comparator.comparing(ResourceKey::identifier)).toList()) {
			text(name(facility, definition));
			archive(position, facility, definition);
		}
	}

	private void specialArchive(BlockPos position, FacilitySavedData.Facility facility) {
		if (facility.intake().activeArchive().isPresent()) {
			text(ContainmentUiTranslationKeys.ARCHIVE_ACTIVE);
			return;
		}
		if (FacilityArchives.hasHistory(facility)) {
			button(ContainmentUiTranslationKeys.ARCHIVE_MEMORY, false, (actor, ignored) -> FacilityArchives.start(actor, position, Mode.MEMORY));
		} else {
			text(ContainmentUiTranslationKeys.ARCHIVE_NO_HISTORY);
		}
		button(ContainmentUiTranslationKeys.ARCHIVE_TRACE, false, (actor, ignored) -> FacilityArchives.start(actor, position, Mode.TRACE));
		button(ContainmentUiTranslationKeys.ARCHIVE_MIRROR, false, (actor, ignored) -> FacilityArchives.start(actor, position, Mode.MIRROR));
	}

	private void meltdown(SpecimenData specimen, long gameTime) {
		if (specimen.meltdownExpireGameTime() > gameTime) {
			text(ContainmentTranslationKeys.MELTDOWN_COUNTDOWN, Math.ceilDiv(specimen.meltdownExpireGameTime() - gameTime, 20));
		}
	}

	private void archive(BlockPos position, FacilitySavedData.Facility facility, ResourceKey<AbnormalityDefinition> species) {
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		if (definition == null) {
			return;
		}

		var research = facility.research(species);
		text(ContainmentUiTranslationKeys.RESEARCH_POINTS, research.points());
		for (var stage : definition.researchStages()) {
			if (!research.archiveStages().contains(stage.id())) {
				button(ContainmentUiTranslationKeys.UNLOCK, false, (actor, _) ->
						FacilityStations.unlock(actor, position, species, stage.id()), stage.requiredPoints());
				break;
			}
			for (var section : AbnormalityDefinition.ArchiveSection.values()) {
				if (section != AbnormalityDefinition.ArchiveSection.NAME) {
					stage.archiveEntries().getOrDefault(section, List.of()).forEach(this::text);
				}
			}
		}
	}

	private void bench(BlockPos position, FacilitySavedData.Facility facility) {
		text(ContainmentUiTranslationKeys.ENERGY, facility.settledEnergy());
		for (var entry : facility.researchEntries().entrySet().stream()
				.sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceKey::identifier))).toList()) {
			var species = entry.getKey();
			var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
			if (definition == null) {
				continue;
			}
			for (var id : entry.getValue().blueprints().stream().sorted().toList()) {
				var blueprint = definition.blueprints().get(id);
				if (blueprint != null) {
					button(ContainmentUiTranslationKeys.RECIPE, false, (actor, _) ->
									FacilityStations.research(actor, position, species, id),
							new ItemStack(blueprint.output()).getHoverName(), blueprint.energyCost());
					for (var ingredient : blueprint.ingredients()) {
						text(ContainmentUiTranslationKeys.MATERIAL, new ItemStack(ingredient.item()).getHoverName(), ingredient.count());
					}
				}
			}
		}

		if (actions.isEmpty()) {
			text(ContainmentUiTranslationKeys.NO_BLUEPRINTS);
		}
	}

	private void text(String key, Object... arguments) {
		text(Component.translatable(key, arguments));
	}

	private void text(Component component) {
		rows.add(new Row(component, 0, false));
	}

	void button(String key, boolean input, BiPredicate<ServerPlayer, Long> action, Object... arguments) {
		actions.add(action);
		rows.add(new Row(Component.translatable(key, arguments), actions.size(), input));
	}

	private static Component name(FacilitySavedData.Facility facility, ResourceKey<AbnormalityDefinition> species) {
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		FacilityResearch research = facility.research(species);
		if (definition != null) {
			for (var stage : definition.researchStages()) {
				var names = stage.archiveEntries().get(AbnormalityDefinition.ArchiveSection.NAME);
				if (research.archiveStages().contains(stage.id()) && names != null && !names.isEmpty()) {
					return Component.translatable(names.getFirst());
				}
			}
		}
		return Component.translatable(ContainmentUiTranslationKeys.UNKNOWN);
	}

	private static Component state(SpecimenState state) {
		return Component.translatable(switch (state) {
			case CONTAINED -> ContainmentUiTranslationKeys.CONTAINED;
			case BREACHED -> ContainmentUiTranslationKeys.BREACHED;
			case REVIVING -> ContainmentUiTranslationKeys.REVIVING;
			case RELOCATING -> ContainmentUiTranslationKeys.RELOCATING;
			case DORMANT_EGG, WILD_ACTIVE, WILD_EGG_SHELL -> ContainmentUiTranslationKeys.DORMANT;
		});
	}

	private static String virtue(VirtueType type) {
		return switch (type) {
			case FORTITUDE -> EquipmentRequirementTranslationKeys.FORTITUDE;
			case PRUDENCE -> EquipmentRequirementTranslationKeys.PRUDENCE;
			case TEMPERANCE -> EquipmentRequirementTranslationKeys.TEMPERANCE;
			case JUSTICE -> EquipmentRequirementTranslationKeys.JUSTICE;
		};
	}
}
