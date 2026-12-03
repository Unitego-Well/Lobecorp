package org.unitego.lobecorp.events;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.event.HordeStoppedEvent;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.world.containment.AbnormalityEggShellEntity;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentAlarmLampBlock;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.room.FacilityOrdeals;
import org.unitego.lobecorp.world.containment.work.WorkSessions;
import org.unitego.lobecorp.world.item.component.DormantEggData;
import org.unitego.lobecorp.world.item.tool.DormantEggItem;

import java.util.Optional;
import java.util.UUID;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class ContainmentEvents {
	private static final String DEATH_CANDIDATE = "lobecorp_containment_death_candidate";
	private static final String LIVE_SPECIMEN = "lobecorp_containment_live_specimen";
	private static final int MAINTENANCE_INTERVAL = 100;

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onEntityJoin(EntityJoinLevelEvent event) {
		if (!(event.getLevel() instanceof ServerLevel level)) {
			return;
		}

		var entity = event.getEntity();
		var binding = entity.getPersistentData().read(LIVE_SPECIMEN, UUIDUtil.CODEC);
		if (binding.isEmpty() && LcAbnormalities.findByEntityType(entity.getType()).isEmpty()) {
			return;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		boolean retired = ledger.consumeRetiredEntity(entity.getUUID());
		boolean invalid = binding.filter(id -> ledger.findSpecimenFacility(id)
				.flatMap(facilityId -> ledger.specimen(facilityId, id))
				.filter(specimen -> specimen.entity().filter(entity.getUUID()::equals).isPresent())
				.filter(specimen -> specimen.state() == SpecimenState.CONTAINED || specimen.state() == SpecimenState.BREACHED
						|| specimen.state() == SpecimenState.WILD_ACTIVE).isEmpty()).isPresent();
		if (retired || invalid) {
			event.setCanceled(true);
			entity.discard();
		}
	}

	public static void tickMeltdowns(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		if (now % 20 != 0) {
			return;
		}
		var ledger = FacilitySavedData.get(server);
		for (var specimenId : ledger.tickMeltdowns(now, ContainmentConfig.MELTDOWN_INTERVAL_TICKS.get(),
				ContainmentConfig.MELTDOWN_DURATION_TICKS.get(), ContainmentConfig.MELTDOWN_ENERGY_PENALTY.get())) {
			onBreach(server, specimenId);
		}
		FacilityOrdeals.tick(server, ledger);
	}

	@SubscribeEvent
	public static void onOrdealStopped(HordeStoppedEvent event) {
		FacilitySavedData.get(event.server()).clearOrdeal(event.instance().id());
	}

	public static void onBreach(MinecraftServer server, UUID specimenId) {
		var ledger = FacilitySavedData.get(server);
		var specimen = ledger.findSpecimenFacility(specimenId).flatMap(facilityId -> ledger.specimen(facilityId, specimenId));
		specimen.flatMap(value -> value.unitId()).ifPresent(unitId -> {
			WorkSessions.cancelUnit(server, unitId);
			ledger.unitPosition(unitId).ifPresent(position -> {
				var level = server.getLevel(position.dimension());
				var core = level == null ? null : FacilityStations.loadedCore(level, ledger, unitId);
				if (core != null) {
					core.refreshDoors(level);
				}
			});
		});
	}

	public static void bindLiving(Entity entity, UUID specimenId) {
		entity.getPersistentData().store(LIVE_SPECIMEN, UUIDUtil.CODEC, specimenId);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event) {
		var entity = event.getEntity();
		if (event.isCanceled() || !(entity.level() instanceof ServerLevel)
				|| LcAbnormalities.findByEntityType(entity.getType()).isEmpty()) {
			return;
		}

		entity.getPersistentData().putBoolean(DEATH_CANDIDATE, true);
	}

	public static boolean confirmDeath(ServerLevel level, Entity entity) {
		var data = entity.getPersistentData();
		boolean candidate = data.getBooleanOr(DEATH_CANDIDATE, false);
		data.remove(DEATH_CANDIDATE);
		if (!candidate || entity.getRemovalReason() != Entity.RemovalReason.KILLED) {
			return false;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		var specimenId = ledger.findSpecimenByEntity(entity.getUUID()).orElse(null);
		var facilityId = ledger.findSpecimenFacility(specimenId).orElse(null);
		var location = GlobalPos.of(level.dimension(), entity.blockPosition());
		var specimen = ledger.specimen(facilityId, specimenId).orElse(null);
		long now = level.getServer().overworld().getGameTime();
		if (ContainmentConfig.AUTO_RECONTAIN.get() && specimen != null
				&& ledger.recallBreachedSpecimen(facilityId, specimenId, entity.getUUID(), specimen.claimVersion(), location, now)) {
			dropRecoveryEgg(level.getServer(), ledger, specimenId);
			return true;
		}
		if (!ledger.queueShell(facilityId, specimenId, entity.getUUID(), location, now)) {
			return false;
		}

		spawnPendingShell(level.getServer(), ledger, specimenId);
		return true;
	}

	public static void maintain(MinecraftServer server) {
		long gameTime = server.overworld().getGameTime();
		if (gameTime % MAINTENANCE_INTERVAL != 0) {
			return;
		}

		var ledger = FacilitySavedData.get(server);
		ledger.purgeExpiredWildSlots(gameTime);
		resetDoors(server, ledger);
		for (var specimenId : ledger.pendingShells()) {
			spawnPendingShell(server, ledger, specimenId);
		}
		for (var specimenId : ledger.pendingRecoveryDrops()) {
			dropRecoveryEgg(server, ledger, specimenId);
		}
	}

	public static void coreRemoved(ServerLevel level, GlobalPos position) {
		var server = level.getServer();
		var ledger = FacilitySavedData.get(server);
		var unitId = ledger.unitAt(position).orElse(null);
		var facilityId = ledger.unitFacility(unitId).orElse(null);
		var facility = ledger.facility(facilityId).orElse(null);
		if (facility == null || unitId == null) {
			return;
		}

		for (var entry : facility.specimens().entrySet()) {
			var specimen = entry.getValue();
			if (specimen.state() != SpecimenState.CONTAINED && specimen.state() != SpecimenState.REVIVING
					|| !specimen.unitId().map(unitId::equals).orElseGet(() -> specimen.unit().filter(position::equals).isPresent())) {
				continue;
			}

			var specimenId = entry.getKey();
			var dormant = specimen.withState(SpecimenState.DORMANT_EGG, Optional.empty(), Optional.empty(),
					Optional.of(position), 0, specimen.migrationExpireGameTime(), 0, specimen.stability()).withRecoveryDrop(true);
			if (!ledger.tryTransitionSpecimen(facilityId, specimenId, specimen.state(), specimen.claimVersion(), dormant)) {
				continue;
			}

			specimen.entity().ifPresent(entityId -> retireEntity(server, ledger, entityId));
			dropRecoveryEgg(server, ledger, specimenId);
		}

		ledger.unregisterUnit(unitId);
		resetDoors(server, ledger);
	}

	private static void dropRecoveryEgg(MinecraftServer server, FacilitySavedData ledger, UUID specimenId) {
		var facilityId = ledger.findSpecimenFacility(specimenId).orElse(null);
		var specimen = ledger.specimen(facilityId, specimenId).orElse(null);
		if (specimen == null || !specimen.pendingRecoveryDrop() || specimen.lastPosition().isEmpty()) {
			return;
		}

		var position = specimen.lastPosition().get();
		var level = server.getLevel(position.dimension());
		if (level == null || !level.isLoaded(position.pos())) {
			return;
		}

		var egg = new DormantEggData(specimen.definition(), specimenId, specimen.claimVersion(), false, Optional.empty());
		var drop = new ItemEntity(level, position.pos().getX() + 0.5, position.pos().getY() + 0.5,
				position.pos().getZ() + 0.5, DormantEggItem.create(egg));
		if (level.addFreshEntity(drop) && !ledger.finishRecoveryDrop(facilityId, specimenId, specimen.claimVersion())) {
			drop.discard();
		}
	}

	public static void doorRemoved(ServerLevel level, GlobalPos position) {
		var ledger = FacilitySavedData.get(level.getServer());
		ledger.releaseDoor(position);
		resetDoors(level.getServer(), ledger);
	}

	public static void retireEntity(MinecraftServer server, FacilitySavedData ledger, UUID entityId) {
		for (var level : server.getAllLevels()) {
			var entity = level.getEntity(entityId);
			if (entity != null) {
				entity.discard();
				return;
			}
		}
		ledger.retireEntity(entityId);
	}

	private static void resetDoors(MinecraftServer server, FacilitySavedData ledger) {
		for (var position : ledger.doorsToReset()) {
			var level = server.getLevel(position.dimension());
			if (level == null || !level.isLoaded(position.pos())) {
				continue;
			}

			var state = level.getBlockState(position.pos());
			if (state.getBlock() instanceof AirtightDoorBlock door) {
				door.updateAccess(level, position.pos(), state, false, AirtightDoorBlock.Lamp.STANDBY);
			}
			ContainmentAlarmLampBlock.setLit(level, position.pos(), state, false);
			ledger.completeDoorReset(position);
		}
	}

	private static void spawnPendingShell(MinecraftServer server, FacilitySavedData ledger, UUID specimenId) {
		var facilityId = ledger.findSpecimenFacility(specimenId).orElse(null);
		var specimen = ledger.specimen(facilityId, specimenId).orElse(null);
		if (specimen == null || !specimen.pendingShellSpawn() || specimen.lastPosition().isEmpty()) {
			return;
		}

		var location = specimen.lastPosition().get();
		var level = server.getLevel(location.dimension());
		if (level == null || !level.isLoaded(location.pos())) {
			return;
		}

		long expiry = specimen.wildShellExpireGameTime();
		var shell = new AbnormalityEggShellEntity(LcEntityTypes.ABNORMALITY_EGG_SHELL.get(), level);
		shell.bind(facilityId, specimenId, specimen.definition(), expiry, expiry > 0);
		shell.absSnapTo(location.pos().getX() + 0.5, location.pos().getY(), location.pos().getZ() + 0.5, 0, 0);
		if (!level.addFreshEntity(shell)) {
			return;
		}

		var replacement = specimen.withState(specimen.state(), specimen.unit(), Optional.of(shell.getUUID()),
				specimen.lastPosition(), 0, specimen.migrationExpireGameTime(),
				expiry, specimen.stability());
		if (!ledger.tryTransitionSpecimen(facilityId, specimenId, specimen.state(), specimen.claimVersion(), replacement)) {
			shell.discard();
		} else {
			shell.setClaimVersion(ledger.revision());
		}
	}
}
