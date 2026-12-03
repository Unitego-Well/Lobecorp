package org.unitego.lobecorp.world.containment.room;

import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.block.LcBlockEntities;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.item.component.DormantEggData;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class ContainmentCoreBlockEntity extends BlockEntity {
	private static final double MAX_DOOR_DISTANCE_SQUARED = 32 * 32;
	private static final long REVIVAL_COOLDOWN = 200;
	private static final long REVIVAL_RETRY_INTERVAL = 20;
	private UUID facilityId;
	private UUID unitId = UUID.randomUUID();
	private UUID specimenId;
	private final Set<BlockPos> doors = new LinkedHashSet<>();
	private ContainmentRoomSnapshot snapshot;
	private ContainmentRoomSnapshot lastSealedRoom;
	private DangerLevel sampledRating;
	private long nextRevivalAttempt;

	public ContainmentCoreBlockEntity(BlockPos position, BlockState state) {
		super(LcBlockEntities.CONTAINMENT_CORE.get(), position, state);
	}

	public UUID facilityId() {
		return facilityId;
	}

	public UUID unitId() {
		return unitId;
	}

	public UUID specimenId() {
		return specimenId;
	}

	public boolean containsInterior(ServerLevel level, BlockPos position) {
		var room = refreshRoom(level);
		if (!sealed(room)) {
			room = lastSealedRoom;
		}
		return room != null && room.interiorPositions().contains(position);
	}

	public void assignSupervisor(ServerLevel level, UUID supervisor) {
		if (facilityId == null) {
			facilityId = UUID.randomUUID();
			var ledger = FacilitySavedData.get(level.getServer());
			ledger.createFacility(facilityId, supervisor);
			ledger.registerUnit(unitId, facilityId, GlobalPos.of(level.dimension(), getBlockPos()));
			setChanged();
		}
	}

	public boolean joinFacility(ServerLevel level, ContainmentCoreBlockEntity source) {
		if (source == this || facilityId == null || source.facilityId == null || facilityId.equals(source.facilityId)
				|| specimenId != null || getBlockPos().distSqr(source.getBlockPos()) > MAX_DOOR_DISTANCE_SQUARED) {
			return false;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		if (!ledger.moveUnit(unitId, source.facilityId)) {
			return false;
		}
		facilityId = source.facilityId;
		setChanged();
		return true;
	}

	public boolean supervisedBy(ServerLevel level, UUID supervisor) {
		return FacilitySavedData.get(level.getServer()).facility(facilityId)
				.map(facility -> facility.supervisor().equals(supervisor)).orElse(false);
	}

	public boolean linkDoor(ServerLevel level, BlockPos position, BlockState state) {
		if (!(state.getBlock() instanceof IContainmentDoorBlock door) || position.distSqr(getBlockPos()) > MAX_DOOR_DISTANCE_SQUARED) {
			return false;
		}

		var lower = door.resolveControllerPos(level, position, state).immutable();
		var ledger = FacilitySavedData.get(level.getServer());
		if (!level.isLoaded(lower) || !(level.getBlockState(lower).getBlock() instanceof IContainmentDoorBlock)
				|| !ledger.claimDoor(unitId, GlobalPos.of(level.dimension(), lower))) {
			return false;
		}
		if (doors.add(lower)) {
			setChanged();
		}

		updateDoors(level, currentSpecimen(level));
		return true;
	}

	public ContainmentRoomSnapshot refreshRoom(ServerLevel level) {
		var specimen = currentSpecimen(level);
		var definition = specimen == null ? null : LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
		return refreshRoom(level, definition == null ? DangerLevel.ZAYIN : definition.dangerLevel());
	}

	private ContainmentRoomSnapshot refreshRoom(ServerLevel level, DangerLevel rating) {
		var index = ContainmentRoomIndex.get(level.getServer());
		if (snapshot == null || sampledRating != rating || index.isDirty(level.dimension(), getBlockPos())) {
			var interior = getBlockPos().relative(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
			snapshot = index.validateAndTrack(level, getBlockPos(), interior, rating);
			sampledRating = rating;
			if (sealed(snapshot)) {
				lastSealedRoom = snapshot;
			}
		}

		return snapshot;
	}

	public boolean awaken(ServerLevel level, DormantEggData egg, DangerLevel catalyst) {
		if (facilityId == null || specimenId != null && !specimenId.equals(egg.specimenId())) {
			return false;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		var fromFacility = ledger.findSpecimenFacility(egg.specimenId()).orElse(null);
		var specimen = ledger.specimen(fromFacility, egg.specimenId()).orElse(null);
		var definition = LcRegistries.ABNORMALITY.getValue(egg.definition().identifier());
		if (specimen == null || specimen.state() != SpecimenState.DORMANT_EGG
				|| specimen.claimVersion() != egg.claimVersion() || !specimen.definition().equals(egg.definition())
				|| definition == null || definition.dangerLevel() != catalyst
				|| !ledger.hasContainmentCapacity(facilityId, egg.specimenId())) {
			return false;
		}

		var here = GlobalPos.of(level.dimension(), getBlockPos());
		boolean originAlive = specimen.unitId().filter(ledger::hasUnit).isPresent();
		if (originAlive && (!specimen.unitId().get().equals(unitId) || !egg.originUnitId().equals(specimen.unitId()))
				|| !sealed(refreshRoom(level, catalyst))) {
			return false;
		}

		if (originAlive && specimen.reviveExpireGameTime() > 0) {
			long now = level.getServer().overworld().getGameTime();
			long deadline = Math.max(now + REVIVAL_COOLDOWN, specimen.reviveExpireGameTime());
			var reviving = specimen.withState(SpecimenState.REVIVING, Optional.of(here), Optional.empty(),
					Optional.of(here), deadline, specimen.migrationExpireGameTime(), 0, snapshot.stability()).withUnitId(unitId);
			if (!ledger.tryTransferSpecimen(fromFacility, facilityId, egg.specimenId(), specimen.state(),
					specimen.claimVersion(), reviving)) {
				return false;
			}
		} else if (!spawnAndCommit(level, ledger, fromFacility, egg.specimenId(), specimen, definition)) {
			return false;
		}

		specimenId = egg.specimenId();
		setChanged();
		return true;
	}

	private boolean spawnAndCommit(ServerLevel level, FacilitySavedData ledger, UUID fromFacility, UUID id,
	                               SpecimenData specimen, AbnormalityDefinition definition) {
		var here = GlobalPos.of(level.dimension(), getBlockPos());
		Entity spawned = null;
		if (definition.entityType().isPresent()) {
			spawned = definition.entityType().get().get().create(level, EntitySpawnReason.LOAD);
			if (spawned instanceof StandInAbnormalityEntity standIn) {
				standIn.bindDefinition(specimen.definition(), definition);
			}
			if (spawned == null || !placeInside(level, spawned) || !level.addFreshEntity(spawned)) {
				return false;
			}
		}

		var contained = specimen.withState(SpecimenState.CONTAINED, Optional.of(here),
				Optional.ofNullable(spawned).map(Entity::getUUID),
				Optional.of(spawned == null ? here : GlobalPos.of(level.dimension(), spawned.blockPosition())),
				0, specimen.migrationExpireGameTime(), 0, snapshot.stability()).withUnitId(unitId);
		if (specimen.qliphoth() == 0) {
			contained = contained.withWorkResult(definition.qliphothLimit(), contained.claimVersion());
		}
		if (!ledger.tryTransferSpecimen(fromFacility, facilityId, id, specimen.state(), specimen.claimVersion(), contained)) {
			if (spawned != null) {
				spawned.discard();
			}
			return false;
		}

		if (spawned instanceof Mob mob) {
			mob.setPersistenceRequired();
		}
		if (spawned != null) {
			ContainmentEvents.bindLiving(spawned, id);
		}
		return true;
	}

	private boolean placeInside(ServerLevel level, Entity entity) {
		for (var position : snapshot.interiorPositions()) {
			if (snapshot.interiorPositions().contains(position.below())) {
				continue;
			}

			entity.absSnapTo(position.getX() + 0.5, position.getY(), position.getZ() + 0.5, 0, 0);
			var box = entity.getBoundingBox();
			var min = BlockPos.containing(box.minX, box.minY, box.minZ);
			var max = BlockPos.containing(Math.nextDown(box.maxX), Math.nextDown(box.maxY), Math.nextDown(box.maxZ));
			boolean inside = true;
			for (var occupied : BlockPos.betweenClosed(min, max)) {
				if (!snapshot.interiorPositions().contains(occupied) || !level.isLoaded(occupied)) {
					inside = false;
					break;
				}
			}
			if (inside && level.noCollision(entity)) {
				return true;
			}
		}
		return false;
	}

	public Optional<DormantEggData> relocate(ServerLevel level) {
		var ledger = FacilitySavedData.get(level.getServer());
		var specimen = currentSpecimen(level);
		var facility = ledger.facility(facilityId).orElse(null);
		if (facility == null || !facility.canRelocateSpecimen() || specimen == null || specimen.state() != SpecimenState.CONTAINED
				|| level.getGameTime() < specimen.migrationExpireGameTime()) {
			return Optional.empty();
		}

		var entity = specimen.entity().map(level::getEntity).orElse(null);
		if (specimen.entity().isPresent() && entity == null) {
			return Optional.empty();
		}

		long nextMigration = level.getGameTime() + ContainmentConfig.MIGRATION_COOLDOWN.get();
		var dormant = specimen.withState(SpecimenState.DORMANT_EGG, Optional.empty(), Optional.empty(), specimen.lastPosition(),
				0, nextMigration, 0, specimen.stability());
		if (!ledger.tryTransitionSpecimen(facilityId, specimenId, specimen.state(), specimen.claimVersion(), dormant)) {
			return Optional.empty();
		}

		var egg = new DormantEggData(specimen.definition(), specimenId, ledger.revision(), true, Optional.empty());
		if (entity != null) {
			entity.discard();
		}
		specimenId = null;
		setChanged();
		return Optional.of(egg);
	}

	private SpecimenData currentSpecimen(ServerLevel level) {
		var here = GlobalPos.of(level.dimension(), getBlockPos());
		return FacilitySavedData.get(level.getServer()).specimen(facilityId, specimenId)
				.filter(specimen -> specimen.unit().filter(here::equals).isPresent()).orElse(null);
	}

	public static void tick(Level level, BlockPos position, BlockState state, ContainmentCoreBlockEntity core) {
		if (level instanceof ServerLevel server) {
			core.serverTick(server);
		}
	}

	private void serverTick(ServerLevel level) {
		var ledger = FacilitySavedData.get(level.getServer());
		var here = GlobalPos.of(level.dimension(), getBlockPos());
		if (facilityId != null && !ledger.hasUnit(unitId)) {
			ledger.registerUnit(unitId, facilityId, here);
			doors.forEach(door -> ledger.claimDoor(unitId, GlobalPos.of(level.dimension(), door)));
			var legacy = currentSpecimen(level);
			if (legacy != null && legacy.state() != SpecimenState.DORMANT_EGG && legacy.state() != SpecimenState.WILD_EGG_SHELL
					&& legacy.unitId().isEmpty()) {
				ledger.tryTransitionSpecimen(facilityId, specimenId, legacy.state(), legacy.claimVersion(), legacy.withUnitId(unitId));
			}
		}

		var specimen = currentSpecimen(level);
		if (specimen == null && specimenId != null) {
			specimenId = null;
			setChanged();
		}
		refreshRoom(level);
		updateDoors(level, specimen);
		if (specimen == null || specimen.state() != SpecimenState.REVIVING) {
			return;
		}

		long now = level.getServer().overworld().getGameTime();
		if (now >= specimen.reviveExpireGameTime() && now >= nextRevivalAttempt && sealed(snapshot)) {
			nextRevivalAttempt = now + REVIVAL_RETRY_INTERVAL;
			var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
			if (definition != null) {
				spawnAndCommit(level, FacilitySavedData.get(level.getServer()), facilityId, specimenId, specimen, definition);
			}
		}
	}

	private void updateDoors(ServerLevel level, SpecimenData specimen) {
		var facility = FacilitySavedData.get(level.getServer()).facility(facilityId).orElse(null);
		boolean active = facility != null && facility.shiftActive();
		boolean breached = specimen != null && specimen.state() == SpecimenState.BREACHED;
		boolean reviving = specimen != null && specimen.state() == SpecimenState.REVIVING;
		boolean alert = specimen != null && (breached || specimen.state() == SpecimenState.WILD_EGG_SHELL
				|| specimen.meltdownExpireGameTime() > level.getServer().overworld().getGameTime());
		var lamp = alert ? AirtightDoorBlock.Lamp.ALERT : active ? AirtightDoorBlock.Lamp.WORKING : AirtightDoorBlock.Lamp.STANDBY;
		boolean lock = active || alert || reviving;
		var attacker = breached ? specimen.entity().map(level::getEntity).orElse(null) : null;
		if (doors.removeIf(position -> updateDoor(level, position, lamp, lock, breached,
				attacker != null && level.getGameTime() % 20 == 0 && attacker.distanceToSqr(position.getCenter()) <= 9))) {
			setChanged();
		}
		boolean alarm = breached && doors.stream().anyMatch(position -> {
			if (!level.isLoaded(position)) {
				return false;
			}
			var state = level.getBlockState(position);
			return state.getBlock() instanceof IContainmentDoorBlock door && FacilitySavedData.get(level.getServer())
					.isDoorBroken(GlobalPos.of(level.dimension(), position), door.maxDurability());
		});
		FacilitySavedData.get(level.getServer()).alarms(unitId).forEach(position -> {
			if (position.dimension().equals(level.dimension()) && level.isLoaded(position.pos())) {
				ContainmentAlarmLampBlock.setLit(level, position.pos(), level.getBlockState(position.pos()), alarm);
			}
		});
	}

	public void refreshDoors(ServerLevel level) {
		updateDoors(level, currentSpecimen(level));
	}

	private boolean updateDoor(ServerLevel level, BlockPos position, AirtightDoorBlock.Lamp lamp, boolean locked,
	                           boolean breached, boolean hit) {
		var ledger = FacilitySavedData.get(level.getServer());
		var key = GlobalPos.of(level.dimension(), position);
		if (!ledger.ownsDoor(unitId, key)) {
			return true;
		}
		if (!breached) {
			ledger.resetDoorDurability(key);
		}
		if (!level.isLoaded(position)) {
			return false;
		}

		var state = level.getBlockState(position);
		if (!(state.getBlock() instanceof IContainmentDoorBlock door)) {
			FacilitySavedData.get(level.getServer()).releaseDoor(GlobalPos.of(level.dimension(), position));
			return true;
		}
		if (hit && !door.isOpen(level, position, state)) {
			ledger.damageDoor(level, key, 20);
		}
		boolean broken = breached && ledger.isDoorBroken(key, door.maxDurability());
		boolean lock = locked && !broken;
		if (door.lamp(state) != lamp || door.isLocked(state) != lock) {
			door.updateAccess(level, position, state, lock, lamp);
		}
		if (broken) {
			var updated = level.getBlockState(position);
			if (updated.getBlock() == door && !door.isOpen(level, position, updated)) {
				door.setOpen(null, level, updated, position, true);
			}
		}
		return false;
	}

	public boolean hasPoweredSuppressor(ServerLevel level) {
		var room = refreshRoom(level);
		return sealed(room) && room.suppressors().stream().anyMatch(position -> QliphothSuppressorBlock.enabled(level, position));
	}

	public boolean isolates(ServerLevel level, BlockPos origin, ResourceKey<Level> destinationDimension, BlockPos destination) {
		var room = refreshRoom(level);
		if (!sealed(room) || !room.interiorPositions().contains(origin)
				|| level.dimension().equals(destinationDimension) && room.interiorPositions().contains(destination)) {
			return false;
		}
		return room.boundaryDoors().stream().filter(level::isLoaded).map(position -> {
			var state = level.getBlockState(position);
			return state.getBlock() instanceof IContainmentDoorBlock door
					? door.resolveControllerPos(level, position, state) : position;
		}).distinct().filter(level::isLoaded).anyMatch(position -> {
			var state = level.getBlockState(position);
			return state.getBlock() instanceof ContainmentGateBlock gate && gate.energyField(level, position, state);
		});
	}

	private static boolean sealed(ContainmentRoomSnapshot room) {
		return room.status() == ContainmentRoomStatus.SEALED_STABLE || room.status() == ContainmentRoomStatus.SEALED_UNSTABLE;
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (getLevel() instanceof ServerLevel level) {
			ContainmentRoomIndex.get(level.getServer()).unregister(level.dimension(), getBlockPos());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		facilityId = input.read("facility_id", UUIDUtil.CODEC).orElse(null);
		unitId = input.read("unit_id", UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
		specimenId = input.read("specimen_id", UUIDUtil.CODEC).orElse(null);
		doors.clear();
		input.read("doors", BlockPos.CODEC.listOf()).ifPresent(doors::addAll);
		snapshot = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (facilityId != null) {
			output.store("facility_id", UUIDUtil.CODEC, facilityId);
		}
		if (specimenId != null) {
			output.store("specimen_id", UUIDUtil.CODEC, specimenId);
		}
		output.store("unit_id", UUIDUtil.CODEC, unitId);
		output.store("doors", BlockPos.CODEC.listOf(), List.copyOf(doors));
	}
}
