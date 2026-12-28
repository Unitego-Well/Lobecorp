package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.unitego.containment.Containment;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.FacilitySpecialEvents;
import org.unitego.lobecorp.world.containment.FacilitySpecialEvents.ThreeBirds;
import org.unitego.lobecorp.world.containment.room.IContainmentDoorBlock;
import org.unitego.lobecorp.world.containment.room.QliphothSuppressorBlock;
import org.unitego.lobecorp.world.item.component.DormantEggData;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public class FacilitySavedData extends SavedData {
	private static final long EMERGENCY_REVIVAL_TICKS = 200;
	private static final int EXTRACTION_LIMIT = 3;
	private static final Codec<UUID> UUID_KEY = UUIDUtil.STRING_CODEC;
	private static final Codec<Set<GlobalPos>> POSITIONS = GlobalPos.CODEC.listOf().xmap(Set::copyOf, List::copyOf);
	private static final Codec<Set<UUID>> ENTITY_IDS = UUIDUtil.CODEC.listOf().xmap(Set::copyOf, List::copyOf);
	public static final Codec<FacilitySavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(UUID_KEY, Facility.CODEC).optionalFieldOf("facilities", Map.of()).forGetter(data -> data.facilities),
			WildSlot.CODEC.listOf().optionalFieldOf("wild_slots", List.of()).forGetter(data -> List.copyOf(data.wildSlots.values())),
			NON_NEGATIVE_LONG.optionalFieldOf("revision", 0L).forGetter(FacilitySavedData::revision),
			Codec.unboundedMap(UUID_KEY, Unit.CODEC).optionalFieldOf("units", Map.of()).forGetter(data -> data.units),
			POSITIONS.optionalFieldOf("doors_to_reset", Set.of()).forGetter(data -> data.doorsToReset),
			ENTITY_IDS.optionalFieldOf("retired_entities", Set.of()).forGetter(data -> data.retiredEntities),
			GateCleanup.CODEC.listOf().optionalFieldOf("gate_cleanup", List.of()).forGetter(data -> List.copyOf(data.gateCleanup.values()))
	).apply(instance, FacilitySavedData::new));
	static final SavedDataType<FacilitySavedData> TYPE =
			new SavedDataType<>(Identifier.fromNamespaceAndPath(Containment.ID, "integrated_facilities"),
					FacilitySavedData::new, CODEC);

	private final Map<UUID, Facility> facilities;
	private @Nullable Map<UUID, UUID> specimenOwners;
	private final Map<WildRegion, WildSlot> wildSlots = new HashMap<>();
	private final Map<UUID, Unit> units;
	private final Set<GlobalPos> doorsToReset;
	private final Set<UUID> retiredEntities;
	private final Map<GlobalPos, GateCleanup> gateCleanup = new HashMap<>();
	private long revision;
	private Function<ResourceKey<AbnormalityDefinition>, AbnormalityDefinition> definitions =
			key -> LcRegistries.ABNORMALITY.getValue(key.identifier());

	public FacilitySavedData() {
		this(Map.of(), List.of(), 0L, Map.of(), Set.of(), Set.of(), List.of());
	}

	protected FacilitySavedData(Function<ResourceKey<AbnormalityDefinition>, AbnormalityDefinition> definitions) {
		this();
		this.definitions = Objects.requireNonNull(definitions);
	}

	private FacilitySavedData(Map<UUID, Facility> facilities, List<WildSlot> wildSlots, long revision,
	                          Map<UUID, Unit> units, Set<GlobalPos> doorsToReset, Set<UUID> retiredEntities,
	                          List<GateCleanup> gateCleanup) {
		this.facilities = new HashMap<>(facilities);
		for (var slot : wildSlots) {
			this.wildSlots.put(slot.region, slot);
		}

		this.revision = revision;
		this.units = new HashMap<>(units);
		this.doorsToReset = new HashSet<>(doorsToReset);
		this.retiredEntities = new HashSet<>(retiredEntities);
		gateCleanup.forEach(entry -> this.gateCleanup.put(entry.target(), entry));
	}

	public void queueGateCleanup(GateCleanup entry) {
		if (gateCleanup.putIfAbsent(entry.target(), entry) == null) {
			changed();
		}
	}

	public List<GateCleanup> gateCleanup(ResourceKey<Level> dimension, ChunkPos chunk) {
		if (gateCleanup.isEmpty()) {
			return List.of();
		}

		return gateCleanup.values().stream().filter(entry -> entry.target().dimension().equals(dimension)
				&& ChunkPos.containing(entry.target().pos()).equals(chunk)).toList();
	}

	public boolean hasGateCleanup(GlobalPos target) {
		return gateCleanup.containsKey(target) || gateCleanup.values().stream().anyMatch(entry -> entry.anchor().equals(target));
	}

	public void completeGateCleanup(GateCleanup entry) {
		if (gateCleanup.remove(entry.target(), entry)) {
			changed();
		}
	}

	public static final class GateCleanup {
		private static final Codec<GateCleanup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				GlobalPos.CODEC.fieldOf("anchor").forGetter(GateCleanup::anchor),
				BlockPos.CODEC.fieldOf("cell").forGetter(entry -> entry.target().pos()),
				Direction.CODEC.fieldOf("facing").forGetter(GateCleanup::facing),
				Codec.intRange(0, 5).fieldOf("part").forGetter(GateCleanup::part),
				Codec.BOOL.optionalFieldOf("drop_controller", false).forGetter(GateCleanup::drop),
				UUIDUtil.CODEC.optionalFieldOf("unit").forGetter(GateCleanup::unit)
		).apply(instance, GateCleanup::new));

		private final GlobalPos anchor;
		private final GlobalPos target;
		private final Direction facing;
		private final int part;
		private final boolean drop;
		private final Optional<UUID> unit;

		public GateCleanup(GlobalPos anchor, BlockPos position, Direction facing, int part, boolean drop, Optional<UUID> unit) {
			this.anchor = anchor;
			target = GlobalPos.of(anchor.dimension(), position);
			this.facing = facing;
			this.part = part;
			this.drop = drop;
			this.unit = unit;
		}

		public GlobalPos anchor() { return anchor; }
		public GlobalPos target() { return target; }
		public Direction facing() { return facing; }
		public int part() { return part; }
		public boolean drop() { return drop; }
		public Optional<UUID> unit() { return unit; }
	}

	public static FacilitySavedData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public long revision() {
		return revision;
	}

	public Optional<Facility> facility(UUID facilityId) {
		return Optional.ofNullable(facilities.get(facilityId));
	}

	public Optional<AbnormalityDefinition> definition(SpecimenData specimen) {
		return Optional.ofNullable(definitions.apply(specimen.definition()));
	}

	public List<UUID> heldTools() {
		return facilities.values().stream().flatMap(facility -> facility.specimens.entrySet().stream())
				.filter(entry -> entry.getValue().behavior().holder().isPresent())
				.map(Map.Entry::getKey).toList();
	}

	public boolean hasUnit(UUID unitId) {
		return units.containsKey(unitId);
	}

	public void registerUnit(UUID unitId, UUID facilityId, GlobalPos position) {
		if (!units.containsKey(unitId)) {
			units.put(unitId, new Unit(facilityId, position, Set.of(), Map.of(), Map.of(), Set.of(), 0));
			changed();
		}
	}

	public boolean moveUnit(UUID unitId, UUID targetFacilityId) {
		var unit = units.get(unitId);
		if (unit == null || !facilities.containsKey(targetFacilityId)) {
			return false;
		}

		unit.facilityId = targetFacilityId;
		changed();
		return true;
	}

	public Optional<UUID> unitAt(GlobalPos position) {
		return units.entrySet().stream().filter(entry -> entry.getValue().position.equals(position))
				.map(Map.Entry::getKey).findFirst();
	}

	public Optional<UUID> unitFacility(UUID unitId) {
		return Optional.ofNullable(units.get(unitId)).map(unit -> unit.facilityId);
	}

	public Optional<GlobalPos> unitPosition(UUID unitId) {
		return Optional.ofNullable(units.get(unitId)).map(unit -> unit.position);
	}

	public Optional<UUID> doorUnit(GlobalPos position) {
		return units.entrySet().stream().filter(entry -> entry.getValue().doors.contains(position))
				.map(Map.Entry::getKey).findFirst();
	}

	public boolean claimDoor(UUID unitId, GlobalPos position) {
		var unit = units.get(unitId);
		if (unit == null || units.values().stream().anyMatch(other -> other != unit && other.doors.contains(position))) {
			return false;
		}

		if (unit.doors.add(position)) {
			doorsToReset.remove(position);
			changed();
		}
		return true;
	}

	public boolean ownsDoor(UUID unitId, GlobalPos position) {
		var unit = units.get(unitId);
		return unit != null && unit.doors.contains(position);
	}

	public void releaseDoor(GlobalPos position) {
		for (var unit : units.values()) {
			if (unit.doors.remove(position)) {
				var partner = unit.airlocks.remove(position);
				if (partner != null) {
					unit.airlocks.remove(partner);
				}
				unit.damage.remove(position);
				doorsToReset.remove(position);
				changed();
				return;
			}
		}
	}

	public boolean pairAirlock(UUID unitId, GlobalPos first, GlobalPos second) {
		var unit = units.get(unitId);
		if (unit == null || first.equals(second) || !first.dimension().equals(second.dimension())
				|| !unit.doors.contains(first) || !unit.doors.contains(second)
				|| unit.airlocks.containsKey(first) || unit.airlocks.containsKey(second)) {
			return false;
		}
		unit.airlocks.put(first, second);
		unit.airlocks.put(second, first);
		changed();
		return true;
	}

	public boolean unpairAirlock(GlobalPos door) {
		var unit = doorUnit(door).map(units::get).orElse(null);
		var partner = unit == null ? null : unit.airlocks.remove(door);
		if (partner == null) {
			return false;
		}
		unit.airlocks.remove(partner);
		changed();
		return true;
	}

	public boolean canOpenDoor(GlobalPos door, Predicate<GlobalPos> partnerClosed) {
		return airlockPartner(door).map(partnerClosed::test).orElse(true);
	}

	public Optional<GlobalPos> airlockPartner(GlobalPos door) {
		var unit = doorUnit(door).map(units::get).orElse(null);
		return Optional.ofNullable(unit == null ? null : unit.airlocks.get(door));
	}

	public boolean bindAlarm(UUID unitId, GlobalPos position) {
		var unit = units.get(unitId);
		if (unit == null || !unit.position.dimension().equals(position.dimension())
				|| units.values().stream().anyMatch(other -> other != unit && other.alarms.contains(position))) {
			return false;
		}
		if (unit.alarms.add(position)) {
			doorsToReset.remove(position);
			changed();
		}
		return true;
	}

	public Set<GlobalPos> alarms(UUID unitId) {
		var unit = units.get(unitId);
		return unit == null ? Set.of() : Set.copyOf(unit.alarms);
	}

	public void releaseAlarm(GlobalPos position) {
		for (var unit : units.values()) {
			if (unit.alarms.remove(position)) {
				changed();
				break;
			}
		}
	}

	public boolean damageDoor(ServerLevel level, GlobalPos position, int amount) {
		if (!position.dimension().equals(level.dimension()) || !level.isLoaded(position.pos())
				|| !(level.getBlockState(position.pos()).getBlock() instanceof IContainmentDoorBlock door)) {
			return false;
		}
		var state = level.getBlockState(position.pos());
		var anchor = door.resolveControllerPos(level, position.pos(), state);
		if (!level.isLoaded(anchor) || !(level.getBlockState(anchor).getBlock() instanceof IContainmentDoorBlock controller)) {
			return false;
		}
		return damageDoor(GlobalPos.of(position.dimension(), anchor), controller.maxDurability(), amount);
	}

	protected boolean damageDoor(GlobalPos position, int maximum, int amount) {
		var unit = doorUnit(position).map(units::get).orElse(null);
		if (unit == null || amount <= 0) {
			return false;
		}
		int oldDamage = unit.damage.getOrDefault(position, 0);
		int damage = (int) Math.min(maximum, (long) oldDamage + amount);
		if (damage != oldDamage) {
			unit.damage.put(position, damage);
			changed();
		}
		return damage >= maximum;
	}

	public boolean isDoorBroken(GlobalPos position, int maximum) {
		var unit = doorUnit(position).map(units::get).orElse(null);
		return unit != null && unit.damage.getOrDefault(position, 0) >= maximum;
	}

	public boolean resetDoorDurability(GlobalPos position) {
		var unit = doorUnit(position).map(units::get).orElse(null);
		if (unit == null || unit.damage.remove(position) == null) {
			return false;
		}
		changed();
		return true;
	}

	public Set<GlobalPos> doorsToReset() {
		return Set.copyOf(doorsToReset);
	}

	public void completeDoorReset(GlobalPos position) {
		if (doorsToReset.remove(position)) {
			changed();
		}
	}

	public void unregisterUnit(UUID unitId) {
		var unit = units.remove(unitId);
		if (unit != null) {
			facility(unit.facilityId).ifPresent(facility -> facility.threeBirds = Optional.empty());
			doorsToReset.addAll(unit.doors);
			doorsToReset.addAll(unit.alarms);
			changed();
		}
	}

	public boolean recallBreachedSpecimen(UUID facilityId, UUID specimenId, UUID entityId, long expectedVersion,
	                                      GlobalPos deathPosition, long gameTime) {
		var specimen = specimen(facilityId, specimenId).orElse(null);
		if (specimen == null || specimen.state() != SpecimenState.BREACHED || specimen.claimVersion() != expectedVersion
				|| specimen.entity().filter(entityId::equals).isEmpty()) {
			return false;
		}
		boolean validCore = specimen.unitId().map(units::get).filter(unit -> unit.facilityId.equals(facilityId))
				.filter(unit -> specimen.unit().filter(unit.position::equals).isPresent()).isPresent();
		var recovered = specimen.withState(validCore ? SpecimenState.REVIVING : SpecimenState.DORMANT_EGG,
				validCore ? specimen.unit() : Optional.empty(), Optional.empty(), Optional.of(deathPosition),
				validCore ? gameTime + EMERGENCY_REVIVAL_TICKS : 0, specimen.migrationExpireGameTime(), 0, specimen.stability())
				.withRecoveryDrop(!validCore);
		if (!tryTransitionSpecimen(facilityId, specimenId, SpecimenState.BREACHED, expectedVersion, recovered)) {
			return false;
		}
		recordBirdSuppression(requireFacility(facilityId), specimenId);
		return true;
	}

	public void retireEntity(UUID entityId) {
		if (retiredEntities.add(entityId)) {
			changed();
		}
	}

	public boolean consumeRetiredEntity(UUID entityId) {
		if (!retiredEntities.remove(entityId)) {
			return false;
		}

		changed();
		return true;
	}

	public Optional<UUID> findSpecimenFacility(UUID specimenId) {
		return Optional.ofNullable(specimenOwners().get(specimenId));
	}

	private Map<UUID, UUID> specimenOwners() {
		if (specimenOwners == null) {
			var owners = new HashMap<UUID, UUID>();
			facilities.forEach((facilityId, facility) -> facility.specimens.keySet()
					.forEach(specimenId -> owners.putIfAbsent(specimenId, facilityId)));
			specimenOwners = owners;
		}
		return specimenOwners;
	}

	public Optional<UUID> updateBreachedPosition(UUID specimenId, UUID entityId, GlobalPos position) {
		var facilityId = findSpecimenFacility(specimenId).orElse(null);
		var facility = facilities.get(facilityId);
		var specimen = facility == null ? null : facility.specimens.get(specimenId);
		if (specimen == null || specimen.state() != SpecimenState.BREACHED
				|| specimen.entity().filter(entityId::equals).isEmpty()
				|| specimen.lastPosition().filter(position::equals).isPresent()) {
			return Optional.empty();
		}

		facility.specimens.put(specimenId, specimen.withLastPosition(position));
		boolean started = startThreeBirds(facility, specimenId);
		changed();
		return started ? Optional.of(facilityId) : Optional.empty();
	}

	public Optional<SpecimenData> specimen(UUID facilityId, UUID specimenId) {
		var facility = facilities.get(facilityId);
		return facility == null ? Optional.empty() : facility.specimen(specimenId);
	}

	public Optional<UUID> findSpecimenByEntity(UUID entityId) {
		return facilities.values().stream().flatMap(facility -> facility.specimens.entrySet().stream())
				.filter(entry -> entry.getValue().entity().filter(entityId::equals).isPresent())
				.map(Map.Entry::getKey).findFirst();
	}

	public Optional<WildSlot> findWildSlot(UUID specimenId) {
		return wildSlots.values().stream().filter(slot -> slot.specimenId.equals(specimenId)).findFirst();
	}

	public List<UUID> pendingShells() {
		return facilities.values().stream().flatMap(facility -> facility.specimens.entrySet().stream())
				.filter(entry -> entry.getValue().pendingShellSpawn()).map(Map.Entry::getKey).toList();
	}

	public List<UUID> pendingRecoveryDrops() {
		return facilities.values().stream().flatMap(facility -> facility.specimens.entrySet().stream())
				.filter(entry -> entry.getValue().pendingRecoveryDrop()).map(Map.Entry::getKey).toList();
	}

	public boolean finishRecoveryDrop(UUID facilityId, UUID specimenId, long claimVersion) {
		var facility = facilities.get(facilityId);
		var current = facility == null ? null : facility.specimens.get(specimenId);
		if (current == null || current.claimVersion() != claimVersion || !current.pendingRecoveryDrop()) {
			return false;
		}

		facility.specimens.put(specimenId, current.withRecoveryDrop(false));
		changed();
		return true;
	}

	public boolean queueShell(UUID facilityId, UUID specimenId, UUID dyingEntity, GlobalPos position, long gameTime) {
		var facility = facilities.get(facilityId);
		var specimen = facility == null ? null : facility.specimens.get(specimenId);
		if (specimen == null || specimen.entity().filter(dyingEntity::equals).isEmpty()) {
			return false;
		}

		boolean wild = specimen.state() == SpecimenState.WILD_ACTIVE;
		if (!wild && specimen.state() != SpecimenState.BREACHED && specimen.state() != SpecimenState.CONTAINED) {
			return false;
		}

		long expiry = wild ? Math.addExact(gameTime, ContainmentConfig.WILD_SHELL_TIMEOUT.get()) : 0;
		facility.specimens.put(specimenId, specimen.pendingShellAt(position, expiry).withClaimVersion(revision + 1));
		if (specimen.state() == SpecimenState.BREACHED) {
			recordBirdSuppression(facility, specimenId);
		}
		if (wild) {
			findWildSlot(specimenId).ifPresent(slot -> wildSlots.put(slot.region,
					new WildSlot(slot.region, specimenId, revision + 1, Optional.of(expiry))));
		}
		changed();
		return true;
	}

	public void expireWildShell(UUID facilityId, UUID specimenId, long expectedClaimVersion, long gameTime) {
		var facility = facilities.get(facilityId);
		var current = facility == null ? null : facility.specimens.get(specimenId);
		if (current == null || current.state() != SpecimenState.WILD_EGG_SHELL
				|| current.claimVersion() != expectedClaimVersion || current.wildShellExpireGameTime() <= 0
				|| gameTime < current.wildShellExpireGameTime()) {
			return;
		}

		findWildSlot(specimenId).filter(slot -> slot.expired(gameTime)).ifPresent(slot -> wildSlots.remove(slot.region));
		facility.specimens.remove(specimenId);
		specimenOwners = null;
		changed();
	}

	public boolean hasContainmentCapacity(UUID facilityId, UUID entering) {
		var facility = requireFacility(facilityId);
		long local = facility.specimens.entrySet().stream().filter(entry -> occupiesRoom(entry, entering)).count();
		long supervised = facilities.values().stream().filter(other -> other.supervisor.equals(facility.supervisor))
				.flatMap(other -> other.specimens.entrySet().stream()).filter(entry -> occupiesRoom(entry, entering)).count();
		return local < ContainmentConfig.FACILITY_CAPACITY.get() && supervised < ContainmentConfig.SUPERVISOR_CAPACITY.get();
	}

	private static boolean occupiesRoom(Map.Entry<UUID, SpecimenData> entry, UUID entering) {
		var specimen = entry.getValue();
		return !entry.getKey().equals(entering) && specimen.unit().isPresent()
				&& (specimen.state() == SpecimenState.CONTAINED || specimen.state() == SpecimenState.REVIVING
				|| specimen.state() == SpecimenState.BREACHED);
	}

	public boolean createFacility(UUID facilityId, UUID supervisor) {
		if (facilities.containsKey(facilityId)) {
			return false;
		}

		facilities.put(Objects.requireNonNull(facilityId), new Facility(supervisor, Map.of(), Map.of(), 0, 0, false, 0, 0,
				List.of(), 0, 0, 0, false, Optional.empty(), Optional.empty(), Optional.empty()));
		changed();
		return true;
	}

	public boolean addSpecimen(UUID facilityId, UUID specimenId, SpecimenData specimen) {
		var facility = requireFacility(facilityId);
		var owners = specimenOwners();
		if (owners.containsKey(specimenId)) {
			return false;
		}

		facility.specimens.put(Objects.requireNonNull(specimenId), specimen.withClaimVersion(revision + 1));
		owners.put(specimenId, facilityId);
		changed();
		return true;
	}

	public boolean tryTransitionSpecimen(UUID facilityId, UUID specimenId, SpecimenState expectedState,
	                                     long expectedClaimVersion, SpecimenData replacement) {
		return tryTransferSpecimen(facilityId, facilityId, specimenId, expectedState, expectedClaimVersion, replacement);
	}

	public boolean tryTransferSpecimen(UUID fromFacilityId, UUID toFacilityId, UUID specimenId, SpecimenState expectedState,
	                                   long expectedClaimVersion, SpecimenData replacement) {
		var facility = requireFacility(fromFacilityId);
		var target = requireFacility(toFacilityId);
		var current = facility.specimens.get(specimenId);
		if (current == null || current.state() != expectedState || current.claimVersion() != expectedClaimVersion
				|| !current.definition().equals(replacement.definition())
				|| target != facility && target.specimens.containsKey(specimenId)) {
			return false;
		}

		var next = replacement.withClaimVersion(revision + 1);
		if (target != facility) {
			facility.specimens.remove(specimenId);
			specimenOwners = null;
		}
		target.specimens.put(specimenId, next);
		changed();
		return true;
	}

	public void recordPositiveBoxes(UUID facilityId, ResourceKey<AbnormalityDefinition> species, long boxes) {
		if (boxes <= 0) {
			throw new IllegalArgumentException("Positive box count must be greater than zero");
		}

		var facility = requireFacility(facilityId);
		if (!facility.shiftActive) {
			throw new IllegalStateException("Work energy requires an active shift");
		}
		Objects.requireNonNull(definitions.apply(species), "Unknown abnormality");
		long pending = Math.addExact(facility.pendingShiftEnergy, boxes);
		var research = facility.research(species).award(boxes);
		facility.research.put(species, research);
		facility.pendingShiftEnergy = pending;
		changed();
	}

	public boolean recordToolEnergy(UUID facilityId, long energy) {
		var facility = facilities.get(facilityId);
		if (facility == null || !facility.shiftActive || energy <= 0 || facility.pendingShiftEnergy > Long.MAX_VALUE - energy) {
			return false;
		}
		facility.pendingShiftEnergy += energy;
		changed();
		return true;
	}

	public boolean hasActiveMeltdowns(UUID facilityId, long now) {
		var facility = facilities.get(facilityId);
		return facility != null && facility.specimens.values().stream().anyMatch(specimen -> activeMeltdown(specimen, now));
	}

	public boolean tryRewindMeltdowns(UUID facilityId, UUID clockId, SpecimenData expected, SpecimenData replacement, long now) {
		var facility = facilities.get(facilityId);
		var clock = facility == null ? null : facility.specimens.get(clockId);
		if (clock == null || !facility.shiftActive || clock.state() != SpecimenState.CONTAINED
				|| clock.claimVersion() != expected.claimVersion() || !clock.definition().equals(replacement.definition())
				|| !hasActiveMeltdowns(facilityId, now)) {
			return false;
		}
		facility.specimens.put(clockId, replacement.withClaimVersion(revision + 1));
		facility.specimens.replaceAll((id, specimen) -> activeMeltdown(specimen, now) ? specimen.withMeltdown(0) : specimen);
		changed();
		return true;
	}

	private static boolean activeMeltdown(SpecimenData specimen, long now) {
		return specimen.state() == SpecimenState.CONTAINED && specimen.meltdownExpireGameTime() > now;
	}

	public boolean recordToolObservation(UUID facilityId, ResourceKey<AbnormalityDefinition> species, long maxPoints) {
		var facility = facilities.get(facilityId);
		var definition = definitions.apply(species);
		if (facility == null || !facility.shiftActive || definition == null || definition.toolBehavior().isEmpty() || maxPoints <= 0) {
			return false;
		}

		var research = facility.research(species);
		long remaining = maxPoints;
		for (var stage : definition.researchStages()) {
			if (research.archiveStages().contains(stage.id())) {
				remaining -= Math.min(remaining, stage.requiredPoints());
			}
		}
		if (research.points() >= remaining) {
			return false;
		}
		facility.research.put(species, research.award(1));
		changed();
		return true;
	}

	public boolean trySettleWork(UUID facilityId, UUID unitId, UUID specimenId, long expectedClaimVersion,
	                             int positiveBoxes, int qliphothDelta) {
		return trySettleWork(facilityId, unitId, specimenId, expectedClaimVersion, positiveBoxes, qliphothDelta, 0, false);
	}

	public boolean trySettleWork(UUID facilityId, UUID unitId, UUID specimenId, long expectedClaimVersion,
	                             int positiveBoxes, int qliphothDelta, long now, boolean poweredSuppressor) {
		return trySettleWork(facilityId, unitId, specimenId, expectedClaimVersion, positiveBoxes, qliphothDelta, now,
				poweredSuppressor, null);
	}

	public boolean trySettleWork(UUID facilityId, UUID unitId, UUID specimenId, long expectedClaimVersion,
	                             int positiveBoxes, int qliphothDelta, long now, boolean poweredSuppressor,
	                             @Nullable UUID completedWorker) {
		var facility = facilities.get(facilityId);
		var unit = units.get(unitId);
		var specimen = facility == null ? null : facility.specimens.get(specimenId);
		if (facility == null || !facility.shiftActive || unit == null || !unit.facilityId.equals(facilityId)
				|| specimen == null || specimen.state() != SpecimenState.CONTAINED
				|| specimen.claimVersion() != expectedClaimVersion || specimen.unitId().filter(unitId::equals).isEmpty()) {
			return false;
		}

		var definition = definitions.apply(specimen.definition());
		var research = facility.research(specimen.definition());
		if (definition == null || positiveBoxes < 0 || positiveBoxes > definition.boxCount()
				|| facility.pendingShiftEnergy > Long.MAX_VALUE - positiveBoxes
				|| research.points() > Long.MAX_VALUE - positiveBoxes || revision == Long.MAX_VALUE) {
			return false;
		}

		int delta = suppressCounterDecrease(unit, specimen.qliphoth(), qliphothDelta, now, poweredSuppressor);
		int counter = (int) Math.clamp((long) specimen.qliphoth() + delta, 0L, (long) definition.qliphothLimit());
		var nextSpecimen = specimen.withWorkResult(counter, revision + 1);
		if (completedWorker != null && specimen.definition().equals(AbnormalityCatalogEntries.PLAGUE_DOCTOR)) {
			nextSpecimen = blessPlagueDoctor(nextSpecimen, completedWorker);
		}
		if (positiveBoxes > 0) {
			facility.research.put(specimen.definition(), research.award(positiveBoxes));
			facility.pendingShiftEnergy += positiveBoxes;
		}
		facility.specimens.put(specimenId, nextSpecimen);
		changed();
		return true;
	}

	private SpecimenData blessPlagueDoctor(SpecimenData specimen, UUID worker) {
		var blessed = specimen.behavior().bless(worker);
		var updated = specimen.withBehavior(blessed);
		if (blessed.blessedWorkers().size() < FacilitySpecialEvents.BLESSING_LIMIT) {
			return updated;
		}
		var whiteNight = definitions.apply(AbnormalityCatalogEntries.WHITENIGHT);
		return whiteNight == null ? updated
				: updated.withConvertedDefinition(AbnormalityCatalogEntries.WHITENIGHT, whiteNight.qliphothLimit());
	}

	public boolean tryStartSwanRetaliation(UUID specimenId, UUID entityId, long gameTime, int cooldownTicks) {
		var facility = findSpecimenFacility(specimenId).map(facilities::get).orElse(null);
		var specimen = facility == null ? null : facility.specimens.get(specimenId);
		if (specimen == null || specimen.state() != SpecimenState.BREACHED
				|| !specimen.definition().equals(AbnormalityCatalogEntries.DREAM_OF_A_BLACK_SWAN)
				|| specimen.entity().filter(entityId::equals).isEmpty()
				|| gameTime < specimen.behavior().swanCooldownUntil()) {
			return false;
		}
		long deadline = gameTime + Math.min(cooldownTicks, Long.MAX_VALUE - gameTime);
		facility.specimens.put(specimenId, specimen.withBehavior(specimen.behavior().withSwanCooldown(deadline)));
		setDirty();
		return true;
	}

	private static void recordBirdSuppression(Facility facility, UUID specimenId) {
		facility.threeBirds = facility.threeBirds.map(event -> event.suppress(specimenId)).filter(event -> {
			if (event.remaining() > 0) {
				return true;
			}
			var key = AbnormalityCatalogEntries.APOCALYPSE_BIRD;
			var research = facility.research(key);
			facility.research.put(key, research.award(Math.min(FacilitySpecialEvents.APOCALYPSE_RESEARCH,
					Long.MAX_VALUE - research.points())));
			return false;
		});
	}

	private static int suppressCounterDecrease(Unit unit, int counter, int delta, long now, boolean powered) {
		if (unit != null && powered && counter > 0 && delta < 0 && now >= unit.suppressorCooldown) {
			unit.suppressorCooldown = now + Math.min(QliphothSuppressorBlock.COOLDOWN_TICKS, Long.MAX_VALUE - now);
			return delta + 1;
		}
		return delta;
	}

	public long suppressorCooldown(UUID unitId) {
		var unit = units.get(unitId);
		return unit == null ? 0 : unit.suppressorCooldown;
	}

	public boolean tryUnlockResearch(UUID facilityId, ResourceKey<AbnormalityDefinition> species, Identifier stageId) {
		var facility = facilities.get(facilityId);
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		if (facility == null || definition == null) {
			return false;
		}

		var previous = facility.research(species);
		for (var stage : definition.researchStages()) {
			if (previous.archiveStages().contains(stage.id())) {
				continue;
			}
			if (!stage.id().equals(stageId)) {
				return false;
			}
			var next = previous.unlock(stage);
			if (next == previous) {
				return false;
			}
			facility.research.put(species, next);
			changed();
			return true;
		}
		return false;
	}

	public boolean beginShift(UUID facilityId, long target, long gameTime, int intervalTicks) {
		var facility = facilities.get(facilityId);
		if (facility == null || facility.shiftActive || target < 0) {
			return false;
		}

		facility.shiftActive = true;
		facility.energyTarget = target;
		facility.nextMeltdownGameTime = gameTime + intervalTicks;
		changed();
		return true;
	}

	public long settleShift(UUID facilityId) {
		var facility = requireFacility(facilityId);
		long settled = facility.pendingShiftEnergy;
		if (!facility.canSettleEnergy()) {
			return 0;
		}
		if (settled != 0 || facility.shiftActive) {
			facility.settledEnergy = Math.addExact(facility.settledEnergy, settled);
			facility.pendingShiftEnergy = 0;
			facility.shiftActive = false;
			clearFacilityMeltdowns(facility);
			changed();
		}

		return settled;
	}

	public List<UUID> terminateShift(UUID facilityId, long gameTime) {
		return terminateShift(facilityId, gameTime, ContainmentConfig.EMERGENCY_SETTLED_ENERGY_PENALTY.get());
	}

	protected List<UUID> terminateShift(UUID facilityId, long gameTime, long balancePenalty) {
		var facility = requireFacility(facilityId);
		if (!facility.shiftActive) {
			if (facility.threeBirds.isPresent()) {
				facility.threeBirds = Optional.empty();
				changed();
			}
			return List.of();
		}

		facility.settledEnergy -= Math.min(facility.settledEnergy, balancePenalty);
		facility.pendingShiftEnergy = 0;
		facility.shiftActive = false;
		facility.threeBirds = Optional.empty();
		clearFacilityMeltdowns(facility);
		var retired = new ArrayList<UUID>();
		for (var entry : facility.specimens.entrySet()) {
			var specimen = entry.getValue();
			if (specimen.state() != SpecimenState.BREACHED) {
				continue;
			}
			specimen.entity().ifPresent(retired::add);
			var definition = definitions.apply(specimen.definition());
			boolean physical = definition == null || definition.canBreach();
			int counter = definition == null ? specimen.qliphoth() : definition.qliphothLimit();
			boolean validUnit = specimen.unitId().flatMap(this::unitFacility).filter(facilityId::equals).isPresent();
			var recovery = validUnit
					? specimen.withState(physical ? SpecimenState.REVIVING : SpecimenState.CONTAINED,
							specimen.unit(), Optional.empty(), specimen.lastPosition(),
							physical ? gameTime + EMERGENCY_REVIVAL_TICKS : 0, specimen.migrationExpireGameTime(), 0,
							specimen.stability())
					: specimen.withState(SpecimenState.DORMANT_EGG, Optional.empty(), Optional.empty(),
							specimen.unit().or(specimen::lastPosition), 0, specimen.migrationExpireGameTime(), 0,
							specimen.stability()).withRecoveryDrop(true);
			entry.setValue(recovery.withWorkResult(counter, revision + 1));
		}
		changed();
		return List.copyOf(retired);
	}

	private static void clearFacilityMeltdowns(Facility facility) {
		facility.nextMeltdownGameTime = 0;
		facility.meltdownLevel = 0;
		facility.ordealTriggeredInShift = false;
		facility.activeOrdealId = Optional.empty();
		facility.intake = new FacilityIntakeState(Optional.empty(), facility.intake.activeArchive());
		facility.specimens.replaceAll((id, specimen) -> specimen.meltdownExpireGameTime() == 0
				? specimen : specimen.withMeltdown(0));
	}

	public List<UUID> tickMeltdowns(long gameTime, int intervalTicks, int durationTicks, long penalty) {
		return tickMeltdowns(gameTime, intervalTicks, durationTicks, penalty, ignored -> {});
	}

	public List<UUID> tickMeltdowns(long gameTime, int intervalTicks, int durationTicks, long penalty,
	                               Consumer<UUID> onCounterZero) {
		return tickMeltdowns(gameTime, intervalTicks, durationTicks, penalty, onCounterZero, ignored -> false);
	}

	public List<UUID> tickMeltdowns(long gameTime, int intervalTicks, int durationTicks, long penalty,
	                               Consumer<UUID> onCounterZero, Predicate<GlobalPos> poweredSuppressor) {
		var breached = new ArrayList<UUID>();
		var counterZero = new ArrayList<UUID>();
		for (var facility : facilities.values()) {
			if (!facility.shiftActive) {
				continue;
			}

			for (var entry : facility.specimens.entrySet()) {
				var specimen = entry.getValue();
				long deadline = specimen.meltdownExpireGameTime();
				if (specimen.state() != SpecimenState.CONTAINED || deadline == 0 || gameTime < deadline) {
					continue;
				}
				facility.pendingShiftEnergy -= Math.min(facility.pendingShiftEnergy, penalty);
				var unit = specimen.unitId().map(units::get).orElse(null);
				int delta = suppressCounterDecrease(unit, specimen.qliphoth(), -1, gameTime,
						unit != null && poweredSuppressor.test(unit.position));
				int counter = Math.max(0, specimen.qliphoth() + delta);
				entry.setValue(specimen.withMeltdown(0).withWorkResult(counter, revision + 1));
				if (specimen.qliphoth() > 0 && counter == 0) {
					counterZero.add(entry.getKey());
					if (breach(facility, entry, () -> 0)) {
						breached.add(entry.getKey());
					}
				}
				changed();
			}

			if (facility.nextMeltdownGameTime == 0) {
				facility.nextMeltdownGameTime = gameTime + intervalTicks;
				changed();
			} else if (gameTime >= facility.nextMeltdownGameTime) {
				var chosen = facility.specimens.entrySet().stream()
						.filter(entry -> entry.getValue().state() == SpecimenState.CONTAINED
								&& entry.getValue().meltdownExpireGameTime() == 0)
						.min(Map.Entry.comparingByKey());
				if (chosen.isPresent()) {
					var entry = chosen.get();
					entry.setValue(entry.getValue().withMeltdown(gameTime + durationTicks));
					if (facility.meltdownLevel < Integer.MAX_VALUE) {
						facility.meltdownLevel++;
					}
				}
				facility.nextMeltdownGameTime = gameTime + intervalTicks;
				changed();
			}
		}
		counterZero.forEach(onCounterZero);
		return List.copyOf(breached);
	}

	public List<UUID> eligibleOrdealFacilities(int threshold) {
		return facilities.entrySet().stream().filter(entry -> entry.getValue().shiftActive
				&& entry.getValue().meltdownLevel >= threshold && !entry.getValue().ordealTriggeredInShift)
				.map(Map.Entry::getKey).toList();
	}

	public List<GlobalPos> corePositions(UUID facilityId) {
		return units.values().stream().filter(unit -> unit.facilityId.equals(facilityId)).map(unit -> unit.position).toList();
	}

	public boolean markOrdealStarted(UUID facilityId, UUID instanceId) {
		var facility = facilities.get(facilityId);
		if (facility == null || !facility.shiftActive || facility.ordealTriggeredInShift
				|| facilities.values().stream().anyMatch(other -> other.activeOrdealId.filter(instanceId::equals).isPresent()
				|| other.intake.activeArchive().filter(instanceId::equals).isPresent())) {
			return false;
		}
		facility.ordealTriggeredInShift = true;
		facility.activeOrdealId = Optional.of(instanceId);
		changed();
		return true;
	}

	public void clearOrdeal(UUID instanceId) {
		for (var facility : facilities.values()) {
			if (facility.activeOrdealId.filter(instanceId::equals).isPresent()) {
				facility.activeOrdealId = Optional.empty();
				changed();
				return;
			}
		}
	}

	public void refundMissingExtraction(UUID facilityId) {
		var facility = facilities.get(facilityId);
		if (facility == null || facility.extractionChoices.isEmpty()
				|| facility.extractionChoices.stream().anyMatch(key -> definitions.apply(key) != null)) {
			return;
		}
		facility.settledEnergy += facility.extractionPaidCost;
		clearExtraction(facility);
		changed();
	}

	public boolean startExtraction(UUID facilityId, List<ResourceKey<AbnormalityDefinition>> availableKeys,
	                               long cost, RandomSource random) {
		var facility = facilities.get(facilityId);
		if (facility == null || cost < 0) {
			return false;
		}
		refundMissingExtraction(facilityId);
		if (!facility.extractionChoices.isEmpty()) {
			return true;
		}
		var candidates = new ArrayList<>(new LinkedHashSet<>(availableKeys));
		candidates.removeIf(key -> definitions.apply(key) == null);
		if (candidates.isEmpty() || facility.settledEnergy < cost || facility.extractionRevision == Long.MAX_VALUE) {
			return false;
		}

		int count = Math.min(EXTRACTION_LIMIT, candidates.size());
		for (int index = 0; index < count; index++) {
			Collections.swap(candidates, index, index + random.nextInt(candidates.size() - index));
		}
		facility.extractionChoices = List.copyOf(candidates.subList(0, count));
		facility.extractionPaidCost = cost;
		facility.extractionRevision++;
		facility.settledEnergy -= cost;
		changed();
		return true;
	}

	public Optional<DormantEggData> selectExtraction(UUID facilityId, int index, long expectedRevision) {
		var facility = facilities.get(facilityId);
		if (facility == null || facility.extractionRevision != expectedRevision || index < 0
				|| index >= facility.extractionChoices.size() || revision == Long.MAX_VALUE) {
			return Optional.empty();
		}
		var key = facility.extractionChoices.get(index);
		if (definitions.apply(key) == null) {
			refundMissingExtraction(facilityId);
			return Optional.empty();
		}
		var egg = issueDormantEgg(facilityId, key);
		egg.ifPresent(ignored -> clearExtraction(facility));
		return egg;
	}

	public Optional<DormantEggData> issueDormantEgg(UUID facilityId, ResourceKey<AbnormalityDefinition> key) {
		var definition = definitions.apply(key);
		if (!facilities.containsKey(facilityId) || definition == null || revision == Long.MAX_VALUE) {
			return Optional.empty();
		}
		var id = UUID.randomUUID();
		var specimen = new SpecimenData(key, SpecimenState.DORMANT_EGG, definition.qliphothLimit(), 1,
				Optional.empty(), Optional.empty(), Optional.empty(), 0, 0, 0, revision + 1);
		if (!addSpecimen(facilityId, id, specimen)) {
			return Optional.empty();
		}
		return Optional.of(new DormantEggData(key, id, specimen.claimVersion(), false, Optional.empty()));
	}

	public boolean offerVisit(UUID facilityId, FacilityIntakeState.Visit visit) {
		var facility = facilities.get(facilityId);
		if (facility == null || !facility.shiftActive || facility.intake.visit().isPresent()
				|| unitFacility(visit.unit()).filter(facilityId::equals).isEmpty() || definitions.apply(visit.definition()) == null) {
			return false;
		}
		facility.intake = new FacilityIntakeState(Optional.of(visit), facility.intake.activeArchive());
		changed();
		return true;
	}

	public Optional<DormantEggData> approveVisit(UUID facilityId, UUID visitId) {
		var facility = facilities.get(facilityId);
		var visit = facility == null ? null : facility.intake.visit().filter(value -> value.id().equals(visitId)).orElse(null);
		if (visit == null || !facility.shiftActive || unitFacility(visit.unit()).filter(facilityId::equals).isEmpty()) {
			return Optional.empty();
		}
		var egg = issueDormantEgg(facilityId, visit.definition());
		egg.ifPresent(ignored -> facility.intake = new FacilityIntakeState(Optional.empty(), facility.intake.activeArchive()));
		return egg;
	}

	public boolean rejectVisit(UUID facilityId, UUID visitId) {
		var facility = facilities.get(facilityId);
		if (facility == null || facility.intake.visit().filter(visit -> visit.id().equals(visitId)).isEmpty()) {
			return false;
		}
		facility.intake = new FacilityIntakeState(Optional.empty(), facility.intake.activeArchive());
		changed();
		return true;
	}

	public boolean markArchiveStarted(UUID facilityId, UUID event) {
		var facility = facilities.get(facilityId);
		if (facility == null || facility.intake.activeArchive().isPresent()
				|| facilities.values().stream().anyMatch(other -> other.activeOrdealId.filter(event::equals).isPresent()
				|| other.intake.activeArchive().filter(event::equals).isPresent())) {
			return false;
		}
		facility.intake = new FacilityIntakeState(facility.intake.visit(), Optional.of(event));
		changed();
		return true;
	}

	public boolean clearArchive(UUID event) {
		for (var facility : facilities.values()) {
			if (facility.intake.activeArchive().filter(event::equals).isPresent()) {
				facility.intake = new FacilityIntakeState(facility.intake.visit(), Optional.empty());
				changed();
				return true;
			}
		}
		return false;
	}

	public List<UUID> activeArchives() {
		return facilities.values().stream().flatMap(facility -> facility.intake.activeArchive().stream()).toList();
	}

	private static void clearExtraction(Facility facility) {
		facility.extractionChoices = List.of();
		facility.extractionPaidCost = 0;
	}

	public void clearMeltdown(UUID specimenId) {
		findSpecimenFacility(specimenId).ifPresent(facilityId -> {
			var facility = facilities.get(facilityId);
			var specimen = facility.specimens.get(specimenId);
			if (specimen.meltdownExpireGameTime() != 0) {
				facility.specimens.put(specimenId, specimen.withMeltdown(0));
				changed();
			}
		});
	}

	public boolean triggerBreach(UUID specimenId, long gameTime) {
		var facility = findSpecimenFacility(specimenId).map(facilities::get).orElse(null);
		if (facility == null) {
			return false;
		}
		for (var entry : facility.specimens.entrySet()) {
			if (entry.getKey().equals(specimenId) && entry.getValue().state() == SpecimenState.CONTAINED) {
				boolean breached = breach(facility, entry, ContainmentConfig.MELTDOWN_ENERGY_PENALTY::get);
				changed();
				return breached;
			}
		}
		return false;
	}

	private boolean breach(Facility facility, Map.Entry<UUID, SpecimenData> entry, LongSupplier penalty) {
		var specimen = entry.getValue();
		var definition = definitions.apply(specimen.definition());
		boolean physical = definition != null && definition.canBreach();
		if (!physical) {
			facility.pendingShiftEnergy -= Math.min(facility.pendingShiftEnergy, penalty.getAsLong());
		}
		entry.setValue(specimen.withState(physical ? SpecimenState.BREACHED : SpecimenState.CONTAINED,
				specimen.unit(), specimen.entity(), specimen.lastPosition(), 0, specimen.migrationExpireGameTime(), 0,
				specimen.stability()).withClaimVersion(revision + 1));
		if (physical) {
			startThreeBirds(facility, entry.getKey());
		}
		return physical;
	}

	private static boolean startThreeBirds(Facility facility, UUID specimenId) {
		if (facility.threeBirds.isPresent()) {
			return false;
		}
		facility.threeBirds = FacilitySpecialEvents.startThreeBirds(facility.specimens, specimenId);
		return facility.threeBirds.isPresent();
	}

	public boolean trySpendSettledEnergy(UUID facilityId, long amount) {
		var facility = requireFacility(facilityId);
		if (amount <= 0 || amount > facility.settledEnergy) {
			return false;
		}

		facility.settledEnergy -= amount;
		changed();
		return true;
	}

	public OptionalLong tryReserveWildSlot(WildRegion region, UUID specimenId, long gameTime) {
		var definition = LcRegistries.ABNORMALITY.getValue(region.definition().identifier());
		var current = wildSlots.get(region);
		if (definition == null || !definition.wildEligible() || current != null && !current.expired(gameTime)) {
			return OptionalLong.empty();
		}
		if (current != null) {
			purgeExpiredWildSlots(gameTime);
		}

		var slot = new WildSlot(region, Objects.requireNonNull(specimenId), revision + 1, Optional.empty());
		wildSlots.put(region, slot);
		changed();
		return OptionalLong.of(slot.claimVersion);
	}

	public OptionalLong transferWildSlotToShell(WildRegion region, long expectedClaimVersion, long gameTime) {
		var current = wildSlots.get(region);
		if (current == null || current.claimVersion != expectedClaimVersion || current.shellExpireGameTime.isPresent()) {
			return OptionalLong.empty();
		}

		long expiry = Math.addExact(gameTime, ContainmentConfig.WILD_SHELL_TIMEOUT.get());
		var slot = new WildSlot(region, current.specimenId, revision + 1, Optional.of(expiry));
		wildSlots.put(region, slot);
		changed();
		return OptionalLong.of(slot.claimVersion);
	}

	public boolean releaseWildSlot(WildRegion region, long expectedClaimVersion) {
		var current = wildSlots.get(region);
		if (current == null || current.claimVersion != expectedClaimVersion) {
			return false;
		}

		wildSlots.remove(region);
		changed();
		return true;
	}

	public Optional<WildSlot> wildSlot(WildRegion region, long gameTime) {
		return Optional.ofNullable(wildSlots.get(region)).filter(slot -> !slot.expired(gameTime));
	}

	public int purgeExpiredWildSlots(long gameTime) {
		int before = wildSlots.size();
		wildSlots.values().removeIf(slot -> slot.expired(gameTime));
		boolean removedShells = false;
		for (var facility : facilities.values()) {
			removedShells |= facility.specimens.values().removeIf(specimen -> specimen.state() == SpecimenState.WILD_EGG_SHELL
					&& specimen.wildShellExpireGameTime() > 0 && gameTime >= specimen.wildShellExpireGameTime());
		}
		if (removedShells) {
			specimenOwners = null;
		}
		if (removedShells || before != wildSlots.size()) {
			changed();
		}

		return before - wildSlots.size();
	}

	private Facility requireFacility(UUID facilityId) {
		return Objects.requireNonNull(facilities.get(facilityId), "Unknown facility");
	}

	private void changed() {
		revision++;
		setDirty();
	}

	private static class Unit {
		private static final Codec<Map<GlobalPos, GlobalPos>> AIRLOCKS = doorEntries(GlobalPos.CODEC);
		private static final Codec<Map<GlobalPos, Integer>> DAMAGE = doorEntries(Codec.intRange(0, Integer.MAX_VALUE));
		private static final Codec<Unit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("facility").forGetter(unit -> unit.facilityId),
				GlobalPos.CODEC.fieldOf("position").forGetter(unit -> unit.position),
				POSITIONS.fieldOf("doors").forGetter(unit -> unit.doors),
				AIRLOCKS.optionalFieldOf("airlocks", Map.of()).forGetter(unit -> unit.airlocks),
				DAMAGE.optionalFieldOf("door_damage", Map.of()).forGetter(unit -> unit.damage),
				POSITIONS.optionalFieldOf("alarms", Set.of()).forGetter(unit -> unit.alarms),
				NON_NEGATIVE_LONG.optionalFieldOf("suppressor_cooldown", 0L).forGetter(unit -> unit.suppressorCooldown)
		).apply(instance, Unit::new));

		private static <T> Codec<Map<GlobalPos, T>> doorEntries(Codec<T> value) {
			Codec<Pair<GlobalPos, T>> entryCodec = RecordCodecBuilder.create(instance -> instance.group(
					GlobalPos.CODEC.fieldOf("door").forGetter(Pair::getFirst),
					value.fieldOf("value").forGetter(Pair::getSecond)
			).apply(instance, Pair::of));
			return entryCodec.listOf().xmap(
					entries -> entries.stream().collect(Collectors.toMap(Pair::getFirst, Pair::getSecond, (first, second) -> second)),
					entries -> entries.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue())).toList());
		}

		private UUID facilityId;
		private final GlobalPos position;
		private final Set<GlobalPos> doors;
		private final Map<GlobalPos, GlobalPos> airlocks;
		private final Map<GlobalPos, Integer> damage;
		private final Set<GlobalPos> alarms;
		private long suppressorCooldown;

		private Unit(UUID facilityId, GlobalPos position, Set<GlobalPos> doors, Map<GlobalPos, GlobalPos> airlocks,
		             Map<GlobalPos, Integer> damage, Set<GlobalPos> alarms, long suppressorCooldown) {
			this.facilityId = facilityId;
			this.position = position;
			this.doors = new HashSet<>(doors);
			this.airlocks = new HashMap<>(airlocks);
			this.damage = new HashMap<>(damage);
			this.alarms = new HashSet<>(alarms);
			this.suppressorCooldown = suppressorCooldown;
		}
	}

	public static class Facility {
		private static final Codec<List<ResourceKey<AbnormalityDefinition>>> EXTRACTION_KEYS =
				ResourceKey.codec(LcRegistrieKeys.ABNORMALITY).listOf().validate(keys ->
						keys.size() <= EXTRACTION_LIMIT && new HashSet<>(keys).size() == keys.size()
								? DataResult.success(keys) : DataResult.error(() -> "Invalid extraction choices"));
		private static final Codec<Facility> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("supervisor").forGetter(Facility::supervisor),
				Codec.unboundedMap(ResourceKey.codec(LcRegistrieKeys.ABNORMALITY), FacilityResearch.CODEC)
						.fieldOf("research").forGetter(facility -> facility.research),
				Codec.unboundedMap(UUID_KEY, SpecimenData.CODEC).fieldOf("specimens").forGetter(facility -> facility.specimens),
				NON_NEGATIVE_LONG.fieldOf("pending_shift_energy").forGetter(Facility::pendingShiftEnergy),
				NON_NEGATIVE_LONG.fieldOf("settled_energy").forGetter(Facility::settledEnergy),
				Codec.BOOL.optionalFieldOf("shift_active", false).forGetter(Facility::shiftActive),
				NON_NEGATIVE_LONG.optionalFieldOf("energy_target", 0L).forGetter(Facility::energyTarget),
				NON_NEGATIVE_LONG.optionalFieldOf("next_meltdown_game_time", 0L).forGetter(Facility::nextMeltdownGameTime),
				EXTRACTION_KEYS.optionalFieldOf("extraction_choices", List.of()).forGetter(Facility::extractionChoices),
				NON_NEGATIVE_LONG.optionalFieldOf("extraction_revision", 0L).forGetter(Facility::extractionRevision),
				NON_NEGATIVE_LONG.optionalFieldOf("extraction_paid_cost", 0L).forGetter(facility -> facility.extractionPaidCost),
				Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("meltdown_level", 0).forGetter(Facility::meltdownLevel),
				Codec.BOOL.optionalFieldOf("ordeal_triggered", false).forGetter(Facility::ordealTriggeredInShift),
				UUIDUtil.CODEC.optionalFieldOf("active_ordeal").forGetter(Facility::activeOrdealId),
				FacilityIntakeState.CODEC.optionalFieldOf("intake").forGetter(facility -> Optional.of(facility.intake)),
				ThreeBirds.CODEC.optionalFieldOf("three_birds").forGetter(Facility::threeBirds)
		).apply(instance, Facility::new));

		private final UUID supervisor;
		private final Map<ResourceKey<AbnormalityDefinition>, FacilityResearch> research;
		private final Map<UUID, SpecimenData> specimens;
		private long pendingShiftEnergy;
		private long settledEnergy;
		private boolean shiftActive;
		private long energyTarget;
		private long nextMeltdownGameTime;
		private List<ResourceKey<AbnormalityDefinition>> extractionChoices;
		private long extractionRevision;
		private long extractionPaidCost;
		private int meltdownLevel;
		private boolean ordealTriggeredInShift;
		private Optional<UUID> activeOrdealId;
		private FacilityIntakeState intake;
		private Optional<ThreeBirds> threeBirds;

		private Facility(UUID supervisor, Map<ResourceKey<AbnormalityDefinition>, FacilityResearch> research,
		                 Map<UUID, SpecimenData> specimens, long pendingShiftEnergy, long settledEnergy,
		                 boolean shiftActive, long energyTarget, long nextMeltdownGameTime,
		                 List<ResourceKey<AbnormalityDefinition>> extractionChoices, long extractionRevision, long extractionPaidCost,
		                 int meltdownLevel, boolean ordealTriggeredInShift, Optional<UUID> activeOrdealId,
		                 Optional<FacilityIntakeState> intake, Optional<ThreeBirds> threeBirds) {
			this.supervisor = Objects.requireNonNull(supervisor);
			this.research = new HashMap<>(research);
			this.specimens = new HashMap<>(specimens);
			this.pendingShiftEnergy = pendingShiftEnergy;
			this.settledEnergy = settledEnergy;
			this.shiftActive = shiftActive;
			this.energyTarget = energyTarget;
			this.nextMeltdownGameTime = nextMeltdownGameTime;
			this.extractionChoices = List.copyOf(extractionChoices);
			this.extractionRevision = extractionRevision;
			this.extractionPaidCost = extractionPaidCost;
			this.meltdownLevel = meltdownLevel;
			this.ordealTriggeredInShift = ordealTriggeredInShift;
			this.activeOrdealId = activeOrdealId;
			this.intake = intake.orElseGet(FacilityIntakeState::empty);
			this.threeBirds = threeBirds;
		}

		public FacilityIntakeState intake() {
			return intake;
		}

		public Optional<ThreeBirds> threeBirds() {
			return threeBirds;
		}

		public List<ResourceKey<AbnormalityDefinition>> extractionChoices() { return extractionChoices; }

		public long extractionRevision() { return extractionRevision; }

		public boolean canSettleEnergy() {
			return settledEnergy <= Long.MAX_VALUE - extractionPaidCost
					&& pendingShiftEnergy <= Long.MAX_VALUE - extractionPaidCost - settledEnergy;
		}

		public int meltdownLevel() { return meltdownLevel; }

		public boolean ordealTriggeredInShift() { return ordealTriggeredInShift; }

		public Optional<UUID> activeOrdealId() { return activeOrdealId; }

		public UUID supervisor() {
			return supervisor;
		}

		public FacilityResearch research(ResourceKey<AbnormalityDefinition> definition) {
			return research.getOrDefault(definition, FacilityResearch.EMPTY);
		}

		public Optional<SpecimenData> specimen(@Nullable UUID specimenId) {
			return Optional.ofNullable(specimens.get(specimenId));
		}

		public boolean hasSpecies(ResourceKey<AbnormalityDefinition> species) {
			return research.containsKey(species)
					|| specimens.values().stream().anyMatch(specimen -> specimen.definition().equals(species));
		}

		public Map<UUID, SpecimenData> specimens() {
			return Map.copyOf(specimens);
		}

		public long pendingShiftEnergy() {
			return pendingShiftEnergy;
		}

		public long settledEnergy() {
			return settledEnergy;
		}

		public boolean shiftActive() {
			return shiftActive;
		}

		public long energyTarget() {
			return energyTarget;
		}

		public long nextMeltdownGameTime() {
			return nextMeltdownGameTime;
		}

		public Map<ResourceKey<AbnormalityDefinition>, FacilityResearch> researchEntries() {
			return Map.copyOf(research);
		}

		public boolean canRelocateSpecimen() {
			return !shiftActive && specimens.values().stream().noneMatch(specimen -> specimen.state() == SpecimenState.BREACHED
					|| specimen.state() == SpecimenState.WILD_EGG_SHELL && specimen.unit().isPresent());
		}
	}

	public static class WildSlot {
		private static final Codec<WildSlot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				WildRegion.CODEC.fieldOf("region").forGetter(WildSlot::region),
				UUIDUtil.CODEC.fieldOf("specimen_id").forGetter(WildSlot::specimenId),
				NON_NEGATIVE_LONG.fieldOf("claim_version").forGetter(WildSlot::claimVersion),
				NON_NEGATIVE_LONG.optionalFieldOf("shell_expire_game_time").forGetter(WildSlot::shellExpireGameTime)
		).apply(instance, WildSlot::new));

		private final WildRegion region;
		private final UUID specimenId;
		private final long claimVersion;
		private final Optional<Long> shellExpireGameTime;

		private WildSlot(WildRegion region, UUID specimenId, long claimVersion, Optional<Long> shellExpireGameTime) {
			this.region = region;
			this.specimenId = specimenId;
			this.claimVersion = claimVersion;
			this.shellExpireGameTime = shellExpireGameTime;
		}

		public WildRegion region() {
			return region;
		}

		public UUID specimenId() {
			return specimenId;
		}

		public long claimVersion() {
			return claimVersion;
		}

		public Optional<Long> shellExpireGameTime() {
			return shellExpireGameTime;
		}

		public boolean expired(long gameTime) {
			return shellExpireGameTime.isPresent() && gameTime >= shellExpireGameTime.get();
		}
	}
}
