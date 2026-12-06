package org.unitego.lobecorp.network.containment;

import org.unitego.lobecorp.world.containment.room.FacilityArchives;
import org.unitego.lobecorp.world.encounter.archive.ArchiveEncounter.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Entry;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Fact;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Value;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload.Tab;
import org.unitego.lobecorp.world.containment.room.FacilityStations;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;

class StationRows {
	static final int REFRESH = 0;
	private final List<Entry> entries = new ArrayList<>();
	private final List<BiPredicate<ServerPlayer, Long>> actions = new ArrayList<>();
	private final List<List<?>> actionKeys = new ArrayList<>();
	private @Nullable List<List<Entry>> windows;
	private int group;

	static StationRows create(ServerPlayer player, BlockPos position, FacilityStations.View view, @Nullable UUID specimenId,
	                          Tab tab, long gameTime) {
		var result = new StationRows();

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
		fact(Fact.ENERGY, amount(facility.settledEnergy()));
		var choices = facility.extractionChoices();
		if (choices.isEmpty()) {
			if (LcAbnormalities.definitionKeys().isEmpty()) {
				fact(Fact.EXTRACTION_EMPTY);
			} else {
				offer(Fact.EXTRACTION_START, (actor, ignored) -> FacilityStations.startExtraction(actor, position),
						amount(ContainmentConfig.EXTRACTION_COST.get()));
			}
			return;
		}
		long revision = facility.extractionRevision();
		for (int index = 0; index < choices.size(); index++) {
			var species = choices.get(index);
			int choice = index;
			if (LcRegistries.ABNORMALITY.getValue(species.identifier()) != null) {
				offerFor(Fact.EXTRACTION_CLAIM, List.of(revision, choice, species),
						(actor, ignored) -> FacilityStations.claimExtraction(actor, position, choice, revision),
						amount(index + 1), name(facility, species));
			}
		}
	}

	boolean acceptsOffset(long offset) {
		return offset >= 0 && offset < windows().size();
	}

	boolean hasMore(int offset) {
		return offset + 1 < windows().size();
	}

	List<Entry> entries(int offset) {
		return windows().get(offset);
	}

	private List<List<Entry>> windows() {
		if (windows == null) {
			windows = ContainmentStationPayload.batches(entries, ContainmentStationPayload.MAX_ENTRIES);
		}
		return windows;
	}

	boolean containsAction(int offset, int id) {
		return id > 0 && entries(offset).stream().anyMatch(entry -> entry.action() == id);
	}

	@Nullable BiPredicate<ServerPlayer, Long> action(int offset, List<Integer> pageActions, int id, StationRows current) {
		if (!pageActions.contains(id) || !containsAction(offset, id)) {
			return null;
		}

		int currentIndex = current.actionKeys.indexOf(actionKeys.get(id - 1));
		return currentIndex < 0 ? null : current.actions.get(currentIndex);
	}

	private void terminal(ServerPlayer player, BlockPos position, FacilityStations.View view, @Nullable UUID specimenId, long gameTime) {
		var specimen = specimenId == null ? null : view.facility().specimens().get(specimenId);
		fact(Fact.UNIT_NUMBER, new Value.Unit(view.unitId()));
		if (specimen == null) {
			fact(Fact.NO_SPECIMEN);
			return;
		}

		fact(Fact.MONITOR, name(view.facility(), specimen.definition()), new Value.State(specimen.state()));
		fact(Fact.QLIPHOTH, amount(specimen.qliphoth()));
		meltdown(specimen, gameTime);
		if (!view.facility().shiftActive()) {
			fact(Fact.NO_SHIFT);
		} else if (specimen.state() == SpecimenState.CONTAINED) {
			var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
			if (definition != null && definition.toolBehavior().isPresent()) {
				offer(Fact.BORROW_TOOL,
						(actor, ignored) -> FacilityStations.useTool(actor, position, specimenId));
			} else {
				for (var type : WorkType.values()) {
					offer(Fact.RESERVE, (actor, ignored) -> FacilityStations.queue(actor, position, type), new Value.Work(type));
				}
				for (var employee : FacilityStations.availableEmployees(player, position, view.facilityId())) {
					var employeeId = employee.getUUID();
					var customName = employee.getCustomName();
					Value employeeName = customName == null ? new Value.UnnamedEmployee() : new Value.EmployeeName(customName);
					for (var type : WorkType.values()) {
						offerFor(Fact.EMPLOYEE_ASSIGN, List.of(employeeId, type), (actor, ignored) ->
										FacilityStations.assignEmployee(actor, position, employeeId, type),
								employeeName, new Value.Work(type));
					}
				}
			}
		}

		group++;
		fact(Fact.SPECIES, name(view.facility(), specimen.definition()));
		archive(position, view.facility(), specimen.definition());
	}

	private void control(ServerPlayer player, BlockPos position, FacilitySavedData.Facility facility, long gameTime) {
		fact(Fact.ENERGY, amount(facility.settledEnergy()));
		facility.threeBirds().ifPresent(event -> fact(Fact.THREE_BIRDS_ACTIVE, amount(event.remaining())));
		offer(Fact.EMPLOYEE_HIRE, (actor, ignored) -> FacilityStations.hireEmployee(actor, position));
		offer(Fact.EXCHANGE_EMERALDS, (actor, ignored) -> FacilityStations.exchange(actor, position, false));
		offer(Fact.EXCHANGE_TRACE, (actor, ignored) -> FacilityStations.exchange(actor, position, true));
		facility.intake().visit().ifPresent(visit -> {
			fact(Fact.VISIT_DISGUISE);
			offerFor(Fact.VISIT_APPROVE, visit.id(), (actor, ignored) ->
					FacilityStations.decideVisit(actor, position, visit.id(), true));
			offerFor(Fact.VISIT_REJECT, visit.id(), (actor, ignored) ->
					FacilityStations.decideVisit(actor, position, visit.id(), false));
		});
		if (facility.shiftActive() && ContainmentConfig.ENABLE_MELTDOWN_ORDEALS.get()) {
			fact(Fact.ORDEAL_LEVEL, amount(facility.meltdownLevel()), amount(ContainmentConfig.ORDEAL_MELTDOWN_THRESHOLD.get()));
			if (facility.activeOrdealId().isPresent()) {
				fact(Fact.ORDEAL_ACTIVE);
			} else if (facility.ordealTriggeredInShift()) {
				fact(Fact.ORDEAL_ENDED);
			}
		}
		if (facility.shiftActive()) {
			fact(Fact.SHIFT, amount(facility.pendingShiftEnergy()), amount(facility.energyTarget()));
			if (facility.pendingShiftEnergy() >= facility.energyTarget()) {
				offer(Fact.SETTLE_SHIFT, (actor, _) -> FacilityStations.settleShift(actor, position));
			}
			offer(Fact.STOP_SHIFT, (actor, _) -> FacilityStations.terminateShift(actor, position));
		} else {
			offer(Fact.START_SHIFT, (actor, target) ->
					FacilityStations.beginShift(actor, position, target));
		}

		for (var virtue : VirtueType.values()) {
			double points = Virtues.basePoints(player, virtue);
			offer(Fact.TRAIN, (actor, _) -> FacilityStations.train(actor, position, virtue),
					new Value.Virtue(virtue), amount(Math.round(points)), amount(FacilityStations.trainingCost(points)));
		}

		var species = new LinkedHashSet<>(facility.researchEntries().keySet());
		for (var specimen : facility.specimens().values()) {
			group++;
			fact(Fact.MONITOR, name(facility, specimen.definition()), new Value.State(specimen.state()));
			meltdown(specimen, gameTime);
			species.add(specimen.definition());
		}

		for (var definition : species) {
			group++;
			fact(Fact.SPECIES, name(facility, definition));
			archive(position, facility, definition);
		}
	}

	private void specialArchive(BlockPos position, FacilitySavedData.Facility facility) {
		if (facility.intake().activeArchive().isPresent()) {
			fact(Fact.ARCHIVE_ACTIVE);
			return;
		}
		if (FacilityArchives.hasHistory(facility)) {
			offer(Fact.ARCHIVE_MEMORY, (actor, ignored) -> FacilityArchives.start(actor, position, Mode.MEMORY));
		} else {
			fact(Fact.ARCHIVE_NO_HISTORY);
		}
		offer(Fact.ARCHIVE_TRACE, (actor, ignored) -> FacilityArchives.start(actor, position, Mode.TRACE));
		offer(Fact.ARCHIVE_MIRROR, (actor, ignored) -> FacilityArchives.start(actor, position, Mode.MIRROR));
	}

	private void meltdown(SpecimenData specimen, long gameTime) {
		if (specimen.meltdownExpireGameTime() > gameTime) {
			fact(Fact.MELTDOWN, amount(Math.ceilDiv(specimen.meltdownExpireGameTime() - gameTime, 20)));
		}
	}

	private void archive(BlockPos position, FacilitySavedData.Facility facility, ResourceKey<AbnormalityDefinition> species) {
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		if (definition == null) {
			return;
		}

		var research = facility.research(species);
		fact(Fact.RESEARCH_POINTS, amount(research.points()));
		for (var stage : definition.researchStages()) {
			if (!research.archiveStages().contains(stage.id())) {
				offerFor(Fact.UNLOCK, List.of(species, stage.id()), (actor, _) -> FacilityStations.unlock(actor, position, species, stage.id()),
						amount(stage.requiredPoints()));
				break;
			}
			for (var section : AbnormalityDefinition.ArchiveSection.values()) {
				if (section != AbnormalityDefinition.ArchiveSection.NAME) {
					for (var key : stage.archiveEntries().getOrDefault(section, List.of())) {
						fact(Fact.ARCHIVE_ENTRY, new Value.DisclosedText(key));
					}
				}
			}
		}
	}

	private void bench(BlockPos position, FacilitySavedData.Facility facility) {
		fact(Fact.ENERGY, amount(facility.settledEnergy()));
		for (var entry : facility.researchEntries().entrySet()) {
			var species = entry.getKey();
			var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
			if (definition == null) {
				continue;
			}
			for (var id : definition.blueprints().keySet()) {
				if (!entry.getValue().canManufacture(definition, id)) {
					continue;
				}
				var blueprint = definition.blueprints().get(id);
				group++;
				offerFor(Fact.RECIPE, List.of(species, id), (actor, _) ->
								FacilityStations.research(actor, position, species, id),
						new Value.Item(BuiltInRegistries.ITEM.getKey(blueprint.output())), amount(blueprint.energyCost()));
				for (var ingredient : blueprint.ingredients()) {
					fact(Fact.MATERIAL, new Value.Item(BuiltInRegistries.ITEM.getKey(ingredient.item())), amount(ingredient.count()));
				}
			}
		}

		if (actions.isEmpty()) {
			fact(Fact.NO_BLUEPRINTS);
		}
	}

	private static Value.Amount amount(long value) {
		return new Value.Amount(value);
	}

	private void fact(Fact fact, Value... values) {
		windows = null;
		entries.add(new Entry(fact, group, 0, List.of(values)));
	}

	void offer(Fact fact, BiPredicate<ServerPlayer, Long> action, Value... values) {
		offerFor(fact, List.of(values), action, values);
	}

	void offerFor(Fact fact, Object target, BiPredicate<ServerPlayer, Long> action, Value... values) {
		windows = null;
		actions.add(action);
		actionKeys.add(List.of(fact, target));
		entries.add(new Entry(fact, group, actions.size(), List.of(values)));
	}

	private static Value name(FacilitySavedData.Facility facility, ResourceKey<AbnormalityDefinition> species) {
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		FacilityResearch research = facility.research(species);
		if (definition != null) {
			for (var stage : definition.researchStages()) {
				var names = stage.archiveEntries().get(AbnormalityDefinition.ArchiveSection.NAME);
				if (research.archiveStages().contains(stage.id()) && names != null && !names.isEmpty()) {
					return new Value.DisclosedText(names.getFirst());
				}
			}
		}
		return new Value.UnknownSpecimen();
	}
}
