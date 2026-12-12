package org.unitego.lobecorp.events;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.event.HordeStoppedEvent;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.AbnormalityTrait;
import org.unitego.lobecorp.world.containment.ToolBehavior;
import org.unitego.lobecorp.world.containment.AbnormalityEggShellEntity;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.FacilitySpecialEvents.ThreeBirds;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
import org.unitego.lobecorp.world.containment.room.IContainmentDoorBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.room.ContainmentGateBlock;
import net.minecraft.core.BlockPos;
import org.unitego.lobecorp.world.containment.room.ContainmentAlarmLampBlock;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.room.FacilityArchives;
import org.unitego.lobecorp.world.containment.room.FacilityOrdeals;
import org.unitego.lobecorp.world.containment.work.WorkSessions;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;
import org.unitego.lobecorp.world.hitbox.HitboxDebugSync;
import org.unitego.lobecorp.world.item.component.DormantEggData;
import org.unitego.lobecorp.world.item.tool.DormantEggItem;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class ContainmentEvents {
	private static final String DEATH_CANDIDATE = "lobecorp_containment_death_candidate";
	private static final String LIVE_SPECIMEN = "lobecorp_containment_live_specimen";
	private static final int MAINTENANCE_INTERVAL = 100;
	private static final ConcurrentLinkedQueue<GateChunk> LOADED_GATE_CHUNKS = new ConcurrentLinkedQueue<>();

	public static void onGateChunkLoad(ChunkEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel level) {
			LOADED_GATE_CHUNKS.add(new GateChunk(level, event.getChunk().getPos()));
		}
	}

	static void clearGateChunks(ServerLevel level) {
		LOADED_GATE_CHUNKS.removeIf(chunk -> chunk.level == level);
	}

	static void clearGateChunks(MinecraftServer server) {
		LOADED_GATE_CHUNKS.removeIf(chunk -> chunk.level.getServer() == server);
	}

	public static void reconcileLoadedGateChunks(ServerTickEvent.Post event) {
		var server = event.getServer();
		FacilitySavedData ledger = null;
		for (int remaining = LOADED_GATE_CHUNKS.size(); remaining > 0; remaining--) {
			var chunk = LOADED_GATE_CHUNKS.poll();
			if (chunk == null) {
				return;
			}
			var owner = chunk.level.getServer();
			if (owner != server) {
				if (!owner.isStopped()) {
					LOADED_GATE_CHUNKS.add(chunk);
				}
				continue;
			}
			if (server.getLevel(chunk.level.dimension()) != chunk.level) {
				continue;
			}

			if (ledger == null) {
				ledger = FacilitySavedData.get(server);
			}
			boolean retry = false;
			for (var cleanup : ledger.gateCleanup(chunk.level.dimension(), chunk.position)) {
				if (ContainmentGateBlock.cleanDeferred(chunk.level, ledger, cleanup)) {
					ledger.completeGateCleanup(cleanup);
				} else {
					retry = true;
				}
			}
			if (retry && chunk.level.hasChunk(chunk.position.x(), chunk.position.z())) {
				LOADED_GATE_CHUNKS.add(chunk);
			}
		}
	}

	private static final class GateChunk {
		private final ServerLevel level;
		private final ChunkPos position;

		private GateChunk(ServerLevel level, ChunkPos position) {
			this.level = level;
			this.position = position;
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onEntityJoin(EntityJoinLevelEvent event) {
		if (!(event.getLevel() instanceof ServerLevel level)) {
			return;
		}

		var entity = event.getEntity();
		var binding = entity.getPersistentData().read(LIVE_SPECIMEN, UUIDUtil.CODEC);
		if (binding.isEmpty() && LcAbnormalities.findByEntityType(entity.getType()).isEmpty()) {
			if (entity instanceof StandInAbnormalityEntity standIn && standIn.definitionKey() != null) {
				bindStandIn(standIn, standIn.definitionKey());
			}
			return;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		boolean retired = ledger.consumeRetiredEntity(entity.getUUID());
		var specimen = binding.flatMap(id -> ledger.findSpecimenFacility(id)
				.flatMap(facilityId -> ledger.specimen(facilityId, id))
				.filter(current -> current.entity().filter(entity.getUUID()::equals).isPresent())
				.filter(current -> current.state() == SpecimenState.CONTAINED || current.state() == SpecimenState.BREACHED
						|| current.state() == SpecimenState.WILD_ACTIVE));
		if (retired || binding.isPresent() && specimen.isEmpty()) {
			event.setCanceled(true);
			entity.discard();
		} else if (entity instanceof StandInAbnormalityEntity standIn) {
			if (specimen.isPresent()) {
				bindStandIn(standIn, specimen.get().definition());
			} else if (standIn.definitionKey() != null) {
				bindStandIn(standIn, standIn.definitionKey());
			} else {
				standIn.bindFromType();
			}
		}
	}

	private static void bindStandIn(StandInAbnormalityEntity entity, ResourceKey<AbnormalityDefinition> key) {
		var definition = LcRegistries.ABNORMALITY.getValue(key.identifier());
		if (definition != null) {
			entity.bindDefinition(key, definition);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onBreachedSpecimenArrival(EntityJoinLevelEvent event) {
		if (!(event.getLevel() instanceof ServerLevel level) || event.isCanceled()) {
			return;
		}

		var entity = event.getEntity();
		var server = level.getServer();
		boundSpecimen(entity).ifPresent(specimenId -> {
			var ledger = FacilitySavedData.get(server);
			var position = GlobalPos.of(level.dimension(), entity.blockPosition());
			ledger.updateBreachedPosition(specimenId, entity.getUUID(), position).flatMap(ledger::facility)
					.ifPresent(facility -> facility.threeBirds()
							.ifPresent(progress -> notifyThreeBirds(server, facility, progress.remaining())));
		});
	}

	public static void rebindConvertedSpecimen(MinecraftServer server, UUID facilityId, SpecimenData specimen) {
		var level = specimen.unit().map(position -> server.getLevel(position.dimension())).orElse(null);
		if (level == null || !(specimen.entity().map(level::getEntity).orElse(null) instanceof StandInAbnormalityEntity standIn)) {
			return;
		}
		bindStandIn(standIn, specimen.definition());
		FacilitySavedData.get(server).facility(facilityId).ifPresent(facility -> {
			var supervisor = server.getPlayerList().getPlayer(facility.supervisor());
			if (supervisor != null && supervisor.level() == level) {
				sendArchiveName(supervisor, standIn);
			}
		});
	}

	public static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof StandInAbnormalityEntity standIn) {
			sendArchiveName(viewer, standIn);
		}
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			HitboxDebugSync.clear(player);
			ToolBehavior.tick(player.level().getServer(), player.getUUID());
		}
	}

	public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			ToolBehavior.tick(player.level().getServer(), player.getUUID());
		}
	}

	public static void sendArchiveName(ServerPlayer viewer, StandInAbnormalityEntity standIn) {
		var ledger = FacilitySavedData.get(viewer.level().getServer());
		var facility = ledger.findSpecimenByEntity(standIn.getUUID()).flatMap(ledger::findSpecimenFacility)
				.flatMap(ledger::facility).filter(value -> value.supervisor().equals(viewer.getUUID())).orElse(null);
		var key = standIn.definitionKey();
		var name = Component.translatable(ContainmentUiTranslationKeys.UNKNOWN);
		if (facility != null && key != null) {
			var definition = LcRegistries.ABNORMALITY.getValue(key.identifier());
			if (definition != null) {
				name = definition.appearance().filter(id -> id.getNamespace().equals("minecraft"))
						.flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional)
						.map(type -> Component.translatable(type.getDescriptionId())).orElse(name);
				var stages = facility.research(key).archiveStages();
				for (var stage : definition.researchStages()) {
					var names = stage.archiveEntries().get(AbnormalityDefinition.ArchiveSection.NAME);
					if (stages.contains(stage.id()) && names != null && !names.isEmpty()) {
						name = Component.translatable(names.getFirst());
						break;
					}
				}
			}
		}
		standIn.sendArchiveName(viewer, name);
	}

	public static void tickMeltdowns(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		if (now % 20 != 0) {
			return;
		}
		var ledger = FacilitySavedData.get(server);
		for (var specimenId : ledger.tickMeltdowns(now, ContainmentConfig.MELTDOWN_INTERVAL_TICKS.get(),
				ContainmentConfig.MELTDOWN_DURATION_TICKS.get(), ContainmentConfig.MELTDOWN_ENERGY_PENALTY.get(),
				id -> ledger.findSpecimenFacility(id).ifPresent(facility ->
						ledger.specimen(facility, id).ifPresent(specimen ->
								ledger.definition(specimen).ifPresent(definition -> {
									var context = new AbnormalityTrait.Context(server, facility, id, specimen, null);
									definition.traits().forEach(trait -> trait.onCounterZero(context));
								}))),
				position -> {
					var level = server.getLevel(position.dimension());
					return level != null && level.isLoaded(position.pos())
							&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core
							&& core.hasPoweredSuppressor(level);
				})) {
			onBreach(server, specimenId);
		}
		FacilityOrdeals.tick(server, ledger);
	}

	@SubscribeEvent
	public static void onSpecimenTeleport(EntityTeleportEvent event) {
		var destination = BlockPos.containing(event.getTargetX(), event.getTargetY(), event.getTargetZ());
		if (blocksSpecimenTravel(event.getEntity(), event.getTargetLevel().dimension(), destination)) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onSpecimenDimensionTravel(EntityTravelToDimensionEvent event) {
		var entity = event.getEntity();
		if (!entity.level().dimension().equals(event.getDimension())
				&& blocksSpecimenTravel(entity, event.getDimension(), entity.blockPosition())) {
			event.setCanceled(true);
		}
	}

	private static boolean blocksSpecimenTravel(Entity entity, ResourceKey<Level> destinationLevel, BlockPos destination) {
		if (!(entity.level() instanceof ServerLevel level)
				|| entity.getPersistentData().read(LIVE_SPECIMEN, UUIDUtil.CODEC).isEmpty()) {
			return false;
		}
		var ledger = FacilitySavedData.get(level.getServer());
		var specimen = ledger.findSpecimenByEntity(entity.getUUID())
				.flatMap(id -> ledger.findSpecimenFacility(id).flatMap(facility -> ledger.specimen(facility, id))).orElse(null);
		if (specimen == null || specimen.state() != SpecimenState.CONTAINED) {
			return false;
		}
		var core = specimen.unitId().map(unit -> FacilityStations.loadedCore(level, ledger, unit)).orElse(null);
		return core != null && core.isolates(level, entity.blockPosition(), destinationLevel, destination);
	}

	public static void onOrdealStopped(HordeStoppedEvent event) {
		var ledger = FacilitySavedData.get(event.server());
		if (!ledger.clearArchive(event.instance().id())) {
			ledger.clearOrdeal(event.instance().id());
		}
	}

	public static void onBreach(MinecraftServer server, UUID specimenId) {
		var ledger = FacilitySavedData.get(server);
		var facilityId = ledger.findSpecimenFacility(specimenId);
		facilityId.flatMap(ledger::facility).ifPresent(facility -> facility.threeBirds()
				.filter(event -> event.starter().equals(specimenId))
				.ifPresent(event -> notifyThreeBirds(server, facility, event.remaining())));
		var specimen = facilityId.flatMap(id -> ledger.specimen(id, specimenId));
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

	public static Optional<UUID> boundSpecimen(Entity entity) {
		return entity.getPersistentData().read(LIVE_SPECIMEN, UUIDUtil.CODEC);
	}

	public static void onDeath(LivingDeathEvent event) {
		var entity = event.getEntity();
		if (event.isCanceled() || !(entity.level() instanceof ServerLevel)) {
			return;
		}
		if (entity instanceof ServerPlayer player) {
			ToolBehavior.tick(player.level().getServer(), player.getUUID());
		}
		boolean nativeEntity = LcAbnormalities.findByEntityType(entity.getType()).isPresent();
		boolean managedStandIn = entity instanceof StandInAbnormalityEntity standIn && standIn.definitionKey() != null
				&& entity.getPersistentData().read(LIVE_SPECIMEN, UUIDUtil.CODEC).isPresent()
				&& Optional.ofNullable(LcRegistries.ABNORMALITY.getValue(standIn.definitionKey().identifier()))
				.filter(AbnormalityDefinition::canBreach).isPresent();
		if (!nativeEntity && !managedStandIn) {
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
		var facility = ledger.facility(facilityId).orElse(null);
		int birdsBefore = facility == null ? 0 : facility.threeBirds().map(ThreeBirds::remaining).orElse(0);
		if (specimen != null) {
			var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
			if (definition != null) {
				var context = new AbnormalityTrait.Context(level.getServer(), facilityId, specimenId, specimen, null);
				definition.traits().forEach(trait -> trait.onSuppressed(context));
			}
		}
		long now = level.getServer().overworld().getGameTime();
		if (ContainmentConfig.AUTO_RECONTAIN.get() && specimen != null
				&& ledger.recallBreachedSpecimen(facilityId, specimenId, entity.getUUID(), specimen.claimVersion(), location, now)) {
			notifyBirdProgress(level, facility, birdsBefore);
			dropRecoveryEgg(level.getServer(), ledger, specimenId);
			entity.spawnAtLocation(level, new ItemStack(LcItems.ECHO_SHARD.get()));
			return true;
		}
		if (!ledger.queueShell(facilityId, specimenId, entity.getUUID(), location, now)) {
			return false;
		}

		notifyBirdProgress(level, facility, birdsBefore);
		spawnPendingShell(level.getServer(), ledger, specimenId);
		entity.spawnAtLocation(level, new ItemStack(LcItems.ECHO_SHARD.get()));
		return true;
	}

	private static void notifyBirdProgress(ServerLevel level, FacilitySavedData.Facility facility, int before) {
		if (before > 0) {
			int remaining = facility.threeBirds().map(ThreeBirds::remaining).orElse(0);
			if (remaining < before) {
				notifyThreeBirds(level.getServer(), facility, remaining);
			}
		}
	}

	private static void notifyThreeBirds(MinecraftServer server, FacilitySavedData.Facility facility, int remaining) {
		var supervisor = server.getPlayerList().getPlayer(facility.supervisor());
		if (supervisor != null) {
			supervisor.sendSystemMessage(remaining == 0 ? Component.translatable(ContainmentUiTranslationKeys.THREE_BIRDS_SETTLED)
					: Component.translatable(ContainmentUiTranslationKeys.THREE_BIRDS_ACTIVE, remaining));
		}
	}

	public static void maintain(MinecraftServer server) {
		long gameTime = server.overworld().getGameTime();
		if (gameTime % MAINTENANCE_INTERVAL != 0) {
			return;
		}

		var ledger = FacilitySavedData.get(server);
		FacilityArchives.reconcile(server, ledger);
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
		WorkSessions.cancelUnit(server, unitId);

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
			if (state.getBlock() instanceof IContainmentDoorBlock door) {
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
