package org.unitego.lobecorp.world.containment.room;

import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;
import org.unitego.lobecorp.world.containment.data.FacilityIntakeState;
import org.unitego.lobecorp.world.containment.work.WorkSessions;
import org.unitego.lobecorp.world.item.tool.DormantEggItem;
import org.unitego.lobecorp.world.item.component.DormantEggData;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public class FacilityStations {
	private static final double USE_DISTANCE_SQUARED = 64;
	private static final double MAX_TRAINING_POINTS = 111;
	private static final int TRAINING_STEP = 25;

	public enum Kind {
		TERMINAL, CONTROL_CONSOLE, RESEARCH_BENCH, SPECIAL_ARCHIVE
	}

	public static Optional<View> resolve(ServerPlayer player, BlockPos stationPosition) {
		var level = player.level();
		if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(stationPosition.getCenter()) > USE_DISTANCE_SQUARED
				|| !level.isLoaded(stationPosition)
				|| !(level.getBlockEntity(stationPosition) instanceof FacilityStationBlockEntity station)
				|| !(station.getBlockState().getBlock() instanceof FacilityStationBlock block) || station.binding() == null) {
			return Optional.empty();
		}

		var ledger = FacilitySavedData.get(level.getServer());
		UUID unitId = block.kind() == Kind.TERMINAL ? station.binding() : null;
		var facilityId = unitId == null ? station.binding() : ledger.unitFacility(unitId).orElse(null);
		var facility = ledger.facility(facilityId).orElse(null);
		if (facility == null || !facility.supervisor().equals(player.getUUID())
				|| unitId != null && loadedCore(level, ledger, unitId) == null) {
			return Optional.empty();
		}
		if (block.kind() == Kind.CONTROL_CONSOLE) {
			ledger.refundMissingExtraction(facilityId);
		}
		return Optional.of(new View(block.kind(), facilityId, unitId, facility));
	}

	public static ContainmentCoreBlockEntity loadedCore(ServerLevel level, FacilitySavedData ledger, UUID unitId) {
		var position = ledger.unitPosition(unitId).orElse(null);
		if (position != null && position.dimension().equals(level.dimension()) && level.isLoaded(position.pos())
				&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core && core.unitId().equals(unitId)) {
			return core;
		}
		return null;
	}

	public static boolean queue(ServerPlayer player, BlockPos station, WorkType type) {
		var view = matching(player, station, Kind.TERMINAL);
		return view != null && view.facility.shiftActive() && WorkSessions.queue(player, view.unitId, type);
	}

	public static List<FacilityEmployee> availableEmployees(ServerPlayer player, BlockPos station, UUID facility) {
		return player.level().getEntitiesOfClass(FacilityEmployee.class, new AABB(station).inflate(64),
				employee -> employee.available() && employee.serves(facility, player.getUUID())).stream()
				.sorted(Comparator.comparingDouble(employee -> employee.distanceToSqr(station.getCenter())))
				.limit(16).toList();
	}

	public static boolean assignEmployee(ServerPlayer player, BlockPos station, UUID employeeId, WorkType type) {
		var view = matching(player, station, Kind.TERMINAL);
		return view != null && view.facility.shiftActive()
				&& availableEmployees(player, station, view.facilityId).stream()
				.filter(employee -> employee.getUUID().equals(employeeId))
				.anyMatch(employee -> WorkSessions.queue(player, employee, view.unitId, type));
	}

	public static boolean hireEmployee(ServerPlayer player, BlockPos station) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		if (view == null) {
			return false;
		}
		var inventory = player.getInventory();
		var materials = allocateMaterials(inventory, new HashMap<>(Map.of(Items.EMERALD, 8L)));
		if (materials == null) {
			return false;
		}
		var level = player.level();
		var employee = LcEntityTypes.FACILITY_EMPLOYEE.get().create(level, EntitySpawnReason.COMMAND);
		if (employee == null) {
			return false;
		}
		employee.hire(view.facilityId, player.getUUID());
		for (var direction : Direction.Plane.HORIZONTAL) {
			var position = station.relative(direction);
			if (!level.isLoaded(position) || !level.getWorldBorder().isWithinBounds(position)) {
				continue;
			}
			employee.absSnapTo(position.getX() + 0.5, position.getY(), position.getZ() + 0.5, 0, 0);
			if (level.noCollision(employee) && level.addFreshEntity(employee)) {
				materials.forEach((slot, count) -> inventory.removeItem(slot, count));
				inventory.setChanged();
				return true;
			}
		}
		employee.discard();
		return false;
	}

	public static boolean useTool(ServerPlayer player, BlockPos station, UUID specimenId) {
		var view = matching(player, station, Kind.TERMINAL);
		if (view == null || !view.facility.shiftActive()) {
			return false;
		}
		var core = loadedCore(player.level(), ledger(player), view.unitId);
		var specimen = view.facility.specimen(specimenId).orElse(null);
		if (core == null || !specimenId.equals(core.specimenId()) || specimen == null
				|| specimen.state() != SpecimenState.CONTAINED) {
			return false;
		}
		var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
		return definition != null && definition.toolBehavior()
				.filter(tool -> tool.use(player, view.facilityId, specimenId, specimen)).isPresent();
	}

	public static boolean beginShift(ServerPlayer player, BlockPos station, long target) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		var ledger = ledger(player);
		if (view == null || target <= 0 || !ledger.beginShift(view.facilityId, target,
				player.level().getServer().overworld().getGameTime(), ContainmentConfig.MELTDOWN_INTERVAL_TICKS.get())) {
			return false;
		}
		var level = player.level();
		var choices = LcAbnormalities.definitionKeys();
		if (!choices.isEmpty()) {
			int offset = level.getRandom().nextInt(choices.size());
			for (int index = 0; index < choices.size(); index++) {
				var definition = choices.get((offset + index) % choices.size());
				var unit = vacantUnit(level, ledger, view.facilityId, definition);
				if (unit.isPresent() && ledger.offerVisit(view.facilityId,
						new FacilityIntakeState.Visit(UUID.randomUUID(), unit.get(), definition))) {
					break;
				}
			}
		}
		return true;
	}

	public static boolean exchange(ServerPlayer player, BlockPos station, boolean trace) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		var choices = LcAbnormalities.definitionKeys();
		if (view == null || choices.isEmpty()) {
			return false;
		}
		var cost = trace ? Map.of(LcItems.ANOMALY_TRACE_CARRIER.get(), 1L) : Map.of(Items.EMERALD, 16L);
		var inventory = player.getInventory();
		var materials = allocateMaterials(inventory, new HashMap<>(cost));
		if (materials == null) {
			return false;
		}
		var ledger = ledger(player);
		var species = choices.get(player.level().getRandom().nextInt(choices.size()));
		return deliverEgg(player, materials, () -> ledger.issueDormantEgg(view.facilityId, species));
	}

	public static boolean decideVisit(ServerPlayer player, BlockPos station, UUID visitId, boolean approve) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		if (view == null) {
			return false;
		}
		var ledger = ledger(player);
		if (!approve) {
			return ledger.rejectVisit(view.facilityId, visitId);
		}
		var visit = view.facility.intake().visit().filter(value -> value.id().equals(visitId)).orElse(null);
		if (visit == null || !eligibleVisitUnit(player.level(), ledger, view.facilityId, visit.unit(), visit.definition())) {
			return false;
		}
		return deliverEgg(player, Map.of(), () -> ledger.approveVisit(view.facilityId, visitId));
	}

	private static Optional<UUID> vacantUnit(ServerLevel level, FacilitySavedData ledger, UUID facility,
	                                         ResourceKey<AbnormalityDefinition> species) {
		for (var position : ledger.corePositions(facility)) {
			if (position.dimension().equals(level.dimension()) && level.isLoaded(position.pos())
					&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core
					&& eligibleVisitUnit(level, ledger, facility, core.unitId(), species)) {
				return Optional.of(core.unitId());
			}
		}
		return Optional.empty();
	}

	private static boolean eligibleVisitUnit(ServerLevel level, FacilitySavedData ledger, UUID facility, UUID unit,
	                                         ResourceKey<AbnormalityDefinition> species) {
		var core = loadedCore(level, ledger, unit);
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		if (core == null || core.specimenId() != null || !facility.equals(core.facilityId())
				|| definition == null || !ledger.hasContainmentCapacity(facility, null)) {
			return false;
		}
		var seed = core.getBlockPos().relative(core.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
		var room = ContainmentRoomValidator.validate(level, seed, definition.dangerLevel());
		return room.status() == ContainmentRoomStatus.SEALED_STABLE || room.status() == ContainmentRoomStatus.SEALED_UNSTABLE;
	}

	private static boolean deliverEgg(ServerPlayer player, Map<Integer, Integer> materials,
	                                  Supplier<Optional<DormantEggData>> issue) {
		var inventory = player.getInventory();
		var destination = planDelivery(inventory::getItem, Inventory.INVENTORY_SIZE, inventory.getMaxStackSize(), materials,
				new ItemStack(LcItems.DORMANT_EGG.get())).orElse(null);
		if (destination == null) {
			return false;
		}
		var egg = issue.get().orElse(null);
		if (egg == null) {
			return false;
		}
		materials.forEach((slot, count) -> inventory.getItem(slot).shrink(count));
		inventory.setItem(destination.slot(), DormantEggItem.create(egg));
		inventory.setChanged();
		return true;
	}

	public static boolean settleShift(ServerPlayer player, BlockPos station) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		if (view == null || !view.facility.shiftActive() || view.facility.pendingShiftEnergy() < view.facility.energyTarget()
				|| !view.facility.canSettleEnergy()) {
			return false;
		}

		WorkSessions.cancelFacility(player.level().getServer(), view.facilityId);
		var ordeal = view.facility.activeOrdealId();
		ledger(player).settleShift(view.facilityId);
		ordeal.ifPresent(id -> FacilityOrdeals.stop(player.level().getServer(), id));
		return true;
	}

	public static boolean terminateShift(ServerPlayer player, BlockPos station) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		if (view == null || !view.facility.shiftActive()) {
			return false;
		}

		var server = player.level().getServer();
		var ledger = ledger(player);
		var ordeal = view.facility.activeOrdealId();
		for (var entityId : ledger.terminateShift(view.facilityId, server.overworld().getGameTime())) {
			ContainmentEvents.retireEntity(server, ledger, entityId);
		}
		WorkSessions.cancelFacility(server, view.facilityId);
		ordeal.ifPresent(id -> FacilityOrdeals.stop(server, id));
		return true;
	}

	public static boolean startExtraction(ServerPlayer player, BlockPos station) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		return view != null && extractionDelivery(player).isPresent()
				&& ledger(player).startExtraction(view.facilityId, LcAbnormalities.definitionKeys(),
				ContainmentConfig.EXTRACTION_COST.get(), player.level().getRandom());
	}

	public static boolean claimExtraction(ServerPlayer player, BlockPos station, int index, long revision) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		return view != null && deliverEgg(player, Map.of(), () -> ledger(player).selectExtraction(view.facilityId, index, revision));
	}

	private static Optional<Delivery> extractionDelivery(ServerPlayer player) {
		var inventory = player.getInventory();
		return planDelivery(inventory::getItem, Inventory.INVENTORY_SIZE, inventory.getMaxStackSize(), Map.of(),
				new ItemStack(LcItems.DORMANT_EGG.get()));
	}

	public static long trainingCost(double basePoints) {
		return 1 + Math.max(0, (long) (basePoints / TRAINING_STEP));
	}

	public static boolean train(ServerPlayer player, BlockPos station, VirtueType type) {
		var view = matching(player, station, Kind.CONTROL_CONSOLE);
		double points = Virtues.basePoints(player, type);
		if (view == null || player.getAttribute(type.attribute()) == null || !Double.isFinite(points)
				|| points >= MAX_TRAINING_POINTS || !ledger(player).trySpendSettledEnergy(view.facilityId, trainingCost(points))) {
			return false;
		}

		Virtues.addBasePoints(player, type, Math.min(1, MAX_TRAINING_POINTS - points));
		return true;
	}

	public static boolean unlock(ServerPlayer player, BlockPos station, ResourceKey<AbnormalityDefinition> species,
	                             Identifier stage) {
		var view = resolve(player, station).orElse(null);
		if (view == null || !view.facility.hasSpecies(species) || !ledger(player).tryUnlockResearch(view.facilityId, species, stage)) {
			return false;
		}
		for (var specimen : view.facility.specimens().values()) {
			if (specimen.definition().equals(species)
					&& specimen.entity().map(player.level()::getEntity).orElse(null) instanceof StandInAbnormalityEntity standIn) {
				ContainmentEvents.sendArchiveName(player, standIn);
			}
		}
		return true;
	}

	public static Map<Identifier, AbnormalityDefinition.Blueprint> availableBlueprints(ServerLevel level,
			ResourceKey<AbnormalityDefinition> species, FacilityResearch research) {
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		if (definition == null) return Map.of();
		var mods = ModContributions.active();
		if (mods != null) return mods.recipes(level, species.identifier(), definition, research);
		var available = new LinkedHashMap<Identifier, AbnormalityDefinition.Blueprint>();
		definition.blueprints().forEach((id, recipe) -> {
			if (research.canManufacture(definition, id)) available.put(id, recipe);
		});
		return available;
	}

	public static boolean research(ServerPlayer player, BlockPos station, ResourceKey<AbnormalityDefinition> species,
	                               Identifier blueprintId) {
		var view = matching(player, station, Kind.RESEARCH_BENCH);
		if (view == null) {
			return false;
		}

		var blueprint = availableBlueprints(player.level(), species, view.facility.research(species)).get(blueprintId);
		if (blueprint == null) {
			return false;
		}
		var inventory = player.getInventory();
		var materialSlots = allocateIngredients(inventory, blueprint);
		if (materialSlots == null) {
			return false;
		}

		var output = new ItemStack(blueprint.output());
		var delivery = planDelivery(inventory::getItem, Inventory.INVENTORY_SIZE, inventory.getMaxStackSize(), materialSlots, output);
		if (delivery.isEmpty() || !ledger(player).trySpendSettledEnergy(view.facilityId, blueprint.energyCost())) {
			return false;
		}

		materialSlots.forEach((slot, count) -> inventory.removeItem(slot, count));
		var destination = delivery.get();
		inventory.setItem(destination.slot(), destination.stack());
		inventory.setChanged();
		return true;
	}

	private static Map<Integer, Integer> allocateIngredients(Inventory inventory, AbnormalityDefinition.Blueprint blueprint) {
		var needed = new HashMap<Item, Long>();
		for (var ingredient : blueprint.ingredients()) {
			needed.merge(ingredient.item(), (long) ingredient.count(), Math::addExact);
		}
		return allocateMaterials(inventory, needed);
	}

	static Map<Integer, Integer> allocateMaterials(Inventory inventory, Map<Item, Long> needed) {
		var slots = new LinkedHashMap<Integer, Integer>();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE && !needed.isEmpty(); slot++) {
			var stack = inventory.getItem(slot);
			long count = needed.getOrDefault(stack.getItem(), 0L);
			if (stack.isEmpty() || count == 0) {
				continue;
			}
			int used = (int) Math.min(count, stack.getCount());
			slots.put(slot, used);
			if (count == used) {
				needed.remove(stack.getItem());
			} else {
				needed.put(stack.getItem(), count - used);
			}
		}
		return needed.isEmpty() ? slots : null;
	}

	public static Optional<Delivery> planDelivery(IntFunction<ItemStack> stacks, int slotCount, int inventoryLimit,
	                                              Map<Integer, Integer> materials, ItemStack output) {
		int limit = Math.min(inventoryLimit, output.getMaxStackSize());
		if (output.isEmpty() || output.getCount() > limit) {
			return Optional.empty();
		}

		int emptySlot = -1;
		for (int slot = 0; slot < slotCount; slot++) {
			var stack = stacks.apply(slot);
			int remaining = stack.getCount() - materials.getOrDefault(slot, 0);
			if (stack.isEmpty() || remaining == 0) {
				if (emptySlot == -1) {
					emptySlot = slot;
				}
			} else if (ItemStack.isSameItemSameComponents(stack, output) && remaining <= limit - output.getCount()) {
				return Optional.of(new Delivery(slot, output.copyWithCount(remaining + output.getCount())));
			}
		}
		return emptySlot < 0 ? Optional.empty() : Optional.of(new Delivery(emptySlot, output.copy()));
	}

	public static class Delivery {
		private final int slot;
		private final ItemStack stack;

		private Delivery(int slot, ItemStack stack) {
			this.slot = slot;
			this.stack = stack;
		}

		public int slot() {
			return slot;
		}

		public ItemStack stack() {
			return stack;
		}
	}

	static View matching(ServerPlayer player, BlockPos position, Kind kind) {
		return resolve(player, position).filter(view -> view.kind == kind).orElse(null);
	}

	private static FacilitySavedData ledger(ServerPlayer player) {
		return FacilitySavedData.get(player.level().getServer());
	}

	public static class View {
		private final Kind kind;
		private final UUID facilityId;
		private final UUID unitId;
		private final FacilitySavedData.Facility facility;

		private View(Kind kind, UUID facilityId, UUID unitId, FacilitySavedData.Facility facility) {
			this.kind = kind;
			this.facilityId = facilityId;
			this.unitId = unitId;
			this.facility = facility;
		}

		public Kind kind() {
			return kind;
		}

		public UUID facilityId() {
			return facilityId;
		}

		public UUID unitId() {
			return unitId;
		}

		public FacilitySavedData.Facility facility() {
			return facility;
		}
	}
}
