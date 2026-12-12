package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.containment.ContainmentSync;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.entity.employee.EmployeeAi;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.ToolBehavior;
import org.unitego.lobecorp.world.containment.AbnormalityTrait;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomSnapshot;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomStatus;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.room.IContainmentDoorBlock;
import org.unitego.lobecorp.world.containment.work.WorkSnapshot.Phase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public class WorkSessions {
	private static final double QUEUE_RANGE_SQUARED = 36;
	private static final double CURIO_GIFT_CHANCE = 0.05;
	private static final Map<MinecraftServer, Map<UUID, WorkSession>> SERVERS = new HashMap<>();

	public static boolean queue(ServerPlayer player, UUID unitId, WorkType workType) {
		return queue(player, new PlayerWorkerProfile(player), unitId, workType);
	}

	public static boolean queue(ServerPlayer supervisor, FacilityEmployee employee, UUID unitId, WorkType workType) {
		return queue(supervisor, (WorkerProfile) employee, unitId, workType);
	}

	private static boolean queue(ServerPlayer player, WorkerProfile profile, UUID unitId, WorkType workType) {
		var worker = profile.workerEntity();
		var level = player.level();
		var server = level.getServer();
		var data = FacilitySavedData.get(server);
		var facilityId = data.unitFacility(unitId).orElse(null);
		var facility = facilityId == null ? null : data.facility(facilityId).orElse(null);
		if (facility == null || !facility.supervisor().equals(player.getUUID()) || !facility.shiftActive()
				|| !player.isAlive() || player.isSpectator() || worker.level() != level || !worker.isAlive()
				|| worker instanceof FacilityEmployee employee && !employee.serves(facilityId, player.getUUID())) {
			return false;
		}

		var core = FacilityStations.loadedCore(level, data, unitId);
		if (core == null || !Objects.equals(core.facilityId(), facilityId) || core.specimenId() == null) {
			return false;
		}

		var specimen = data.specimen(facilityId, core.specimenId()).orElse(null);
		var position = GlobalPos.of(level.dimension(), core.getBlockPos());
		if (specimen == null || specimen.state() != SpecimenState.CONTAINED
				|| specimen.unitId().filter(unitId::equals).isEmpty() || specimen.unit().filter(position::equals).isEmpty()) {
			return false;
		}

		var definition = LcRegistries.ABNORMALITY.getValue(specimen.definition().identifier());
		if (definition == null || definition.toolBehavior().isPresent()) {
			return false;
		}

		var room = core.refreshRoom(level);
		if (!sealed(room.status()) || !allowedQueueRange(worker, room.boundaryDoors())
				|| room.interiorPositions().contains(worker.blockPosition())) {
			return false;
		}

		var sessions = SERVERS.computeIfAbsent(server, ignored -> new HashMap<>());
		if (sessions.containsKey(worker.getUUID()) || sessions.values().stream().anyMatch(session -> session.unit.equals(unitId))) {
			return false;
		}

		if (worker instanceof FacilityEmployee employee && EmployeeAi.plan(level, data, unitId, core.getBlockPos(), room, employee)
				.filter(employee::assign).isEmpty()) {
			return false;
		}
		var session = new WorkSession(profile, player.getUUID(), unitId, facilityId, core.specimenId(), position, workType, specimen, definition, room);
		sessions.put(worker.getUUID(), session);
		send(worker, session, Phase.QUEUED, null);
		return true;
	}

	public static boolean assigned(MinecraftServer server, FacilityEmployee employee, UUID unit) {
		var session = sessions(server).get(employee.getUUID());
		return session != null && session.unit.equals(unit) && session.core.dimension().equals(employee.level().dimension());
	}

	public static boolean interact(ServerPlayer player, UUID sessionId, int opportunity) {
		var session = sessions(player.level().getServer()).get(player.getUUID());
		if (session == null || !session.id.equals(sessionId) || !session.active() || !player.isAlive()
				|| player.isSpectator()) {
			return false;
		}

		var level = player.level();
		var core = coreAt(level, session.core, session.unit);
		var data = FacilitySavedData.get(level.getServer());
		var target = target(level, session);
		if (data.facility(session.facility).filter(FacilitySavedData.Facility::shiftActive).isEmpty()
				|| !validSpecimen(data, session, core, target)) {
			return false;
		}

		var room = core.refreshRoom(level);
		if (!validRoom(room, player, target)) {
			return false;
		}

		session.acceptRoom(room);
		if (!session.interact(player, opportunity, target)) {
			return false;
		}
		data.specimen(session.facility, session.specimen).ifPresent(specimen -> {
			var context = new AbnormalityTrait.Context(level.getServer(), session.facility, session.specimen, specimen, player);
			session.definition.traits().forEach(trait -> trait.onInteract(context));
		});

		send(player, session, Phase.ACTIVE, target);
		return true;
	}

	public static boolean canPass(ServerPlayer player, UUID unitId) {
		var session = sessions(player.level().getServer()).get(player.getUUID());
		if (!player.isAlive() || player.isSpectator()) {
			return false;
		}
		if (session != null && session.unit.equals(unitId) && session.core.dimension().equals(player.level().dimension())) {
			return true;
		}
		var level = player.level();
		var ledger = FacilitySavedData.get(level.getServer());
		var facilityId = ledger.unitFacility(unitId).orElse(null);
		var core = FacilityStations.loadedCore(level, ledger, unitId);
		return core != null && ledger.facility(facilityId)
				.filter(facility -> facility.shiftActive() && facility.supervisor().equals(player.getUUID())).isPresent()
				&& ledger.specimen(facilityId, core.specimenId())
				.filter(specimen -> specimen.state() == SpecimenState.CONTAINED)
				.flatMap(ledger::definition).flatMap(definition -> definition.toolBehavior())
				.filter(tool -> tool.mode() == ToolBehavior.Mode.CHANNELLED).isPresent();
	}

	public static void cancelFacility(MinecraftServer server, UUID facilityId) {
		for (var session : List.copyOf(sessions(server).values())) {
			if (session.facility.equals(facilityId)) {
				finish(server, session, Phase.SHIFT_ENDED);
			}
		}
	}

	public static void cancelUnit(MinecraftServer server, UUID unitId) {
		for (var session : List.copyOf(sessions(server).values())) {
			if (session.unit.equals(unitId)) {
				finish(server, session, Phase.CANCELLED);
			}
		}
	}

	public static void tick(MinecraftServer server) {
		ToolBehavior.tick(server, null);
		for (var session : List.copyOf(sessions(server).values())) {
			update(server, session);
		}
	}

	public static void clear(MinecraftServer server) {
		ToolBehavior.clear(server);
		SERVERS.remove(server);
	}

	public static void leaveLevel(ServerLevel level, ServerPlayer player) {
		var server = level.getServer();
		var session = sessions(server).get(player.getUUID());
		if (session != null && session.core.dimension().equals(level.dimension())) {
			finish(server, session, player.isDeadOrDying() ? Phase.DIED : Phase.CANCELLED);
		}
	}

	private static void update(MinecraftServer server, WorkSession session) {
		var player = resolveWorker(server, session);
		if (player == null) {
			finish(server, session, Phase.CANCELLED);
			return;
		}
		if (!player.isAlive()) {
			finish(server, session, Phase.DIED);
			return;
		}
		if (player.isSpectator() || !(player.level() instanceof ServerLevel level)
				|| !session.core.dimension().equals(level.dimension())) {
			finish(server, session, Phase.CANCELLED);
			return;
		}

		var now = level.getGameTime();
		var data = FacilitySavedData.get(server);
		if (data.facility(session.facility).filter(facility -> facility.shiftActive()
				&& facility.supervisor().equals(session.supervisor)).isEmpty()) {
			finish(server, session, Phase.SHIFT_ENDED);
			return;
		}

		var core = coreAt(level, session.core, session.unit);
		var target = target(level, session);
		if (!validSpecimen(data, session, core, target)) {
			finish(server, session, Phase.CANCELLED);
			return;
		}

		var room = core.refreshRoom(level);
		boolean validRoom = validRoom(room, player, target);
		if (!session.active()) {
			if (session.queuedExpired(now)
					|| !session.wasInside(player.blockPosition()) && !allowedQueueRange(player, session.entranceDoors)) {
				finish(server, session, Phase.CANCELLED);
			} else if (validRoom && (!(player instanceof FacilityEmployee employee) || employee.readyToWork())) {
				data.clearMeltdown(session.specimen);
				session.start(room);
				data.specimen(session.facility, session.specimen).ifPresent(specimen -> {
					var context = new AbnormalityTrait.Context(server, session.facility, session.specimen, specimen, player);
					session.definition.traits().forEach(trait -> trait.onWorkStart(context));
				});
				send(player, session, Phase.ACTIVE, target);
			}
			return;
		}

		if (validRoom) {
			advance(server, player, session, room, target);
		} else if (!session.wasInside(player.blockPosition())) {
			finish(server, session, Phase.LEFT);
		} else if (!sealed(room.status()) && openDoorNear(player, session.entranceDoors)
				&& (target == null || session.wasInside(target.blockPosition()))) {
			if (session.pause()) {
				send(player, session, Phase.ACTIVE, null);
			}
		} else {
			finish(server, session, Phase.CANCELLED);
		}
	}

	private static void advance(MinecraftServer server, LivingEntity player, WorkSession session,
	                            ContainmentRoomSnapshot room, @Nullable LivingEntity target) {
		session.acceptRoom(room);
		boolean complete = session.tick(player, target);
		if (!player.isAlive()) {
			finish(server, session, Phase.DIED);
		} else if (complete) {
			finish(server, session, Phase.COMPLETED);
		} else {
			send(player, session, Phase.ACTIVE, target);
		}
	}

	private static void finish(MinecraftServer server, WorkSession session, Phase phase) {
		if (!sessions(server).remove(session.worker, session)) {
			return;
		}

		var player = resolveWorker(server, session);
		if (player instanceof FacilityEmployee employee && employee.isAlive()) {
			employee.beginExit();
		}
		if (phase == Phase.COMPLETED || phase == Phase.LEFT) {
			var data = FacilitySavedData.get(server);
			var level = server.getLevel(session.core.dimension());
			var core = level == null ? null : coreAt(level, session.core, session.unit);
			boolean settled = settle(server, data, session, player, server.overworld().getGameTime(),
					core != null && core.hasPoweredSuppressor(level), phase);
			if (player != null && level != null && settled && phase == Phase.COMPLETED) {
				var recipient = player instanceof ServerPlayer worker ? worker : server.getPlayerList().getPlayer(session.supervisor);
				var species = session.expected.definition().identifier();
				Consumer<ItemStack> deliver = gift -> {
					var message = Component.translatable(ContainmentUiTranslationKeys.WORK_CURIO_GIFT,
							Component.translatable("abnormality." + species.getNamespace() + "." + species.getPath() + ".name"),
							gift.getHoverName());
					if (deliverCurioGift(level, player, recipient, session.supervisor, gift) && recipient != null) {
						recipient.sendSystemMessage(message);
					}
				};
				var mods = ModContributions.active();
				if (mods != null) {
					mods.reward(level, player, session.supervisor, species, session.type, session.positive(),
							session.definition.boxCount(), deliver);
				} else {
					selectCurioGift(phase, settled, session.positive(), session.definition, player.getRandom())
							.map(ItemStack::new).ifPresent(deliver);
				}
			}
			if (!settled) {
				phase = Phase.CANCELLED;
			}
		}

		if (player != null) {
			send(player, session, phase, null);
		}
		if (!session.worker.equals(session.supervisor)) {
			var supervisor = server.getPlayerList().getPlayer(session.supervisor);
			if (supervisor != null) {
				supervisor.sendSystemMessage(Component.translatable(ContainmentUiTranslationKeys.EMPLOYEE_LOG,
						player == null ? Component.translatable("entity.lobecorp.facility_employee") : player.getDisplayName(),
						Component.translatable(ContainmentUiTranslationKeys.workType(session.type)), session.positive(),
						Component.translatable(ContainmentUiTranslationKeys.employeePhase(phase))));
			}
		}
	}

	static Optional<Item> selectCurioGift(Phase phase, boolean settled, int positiveBoxes,
	                                      AbnormalityDefinition definition, RandomSource random) {
		var curios = definition.equipment().curios();
		if (phase != Phase.COMPLETED || !settled || positiveBoxes * 2L < definition.boxCount()
				|| curios.isEmpty() || random.nextDouble() >= CURIO_GIFT_CHANCE) {
			return Optional.empty();
		}
		return BuiltInRegistries.ITEM.getOptional(curios.get(random.nextInt(curios.size())));
	}

	static boolean deliverCurioGift(ServerLevel level, LivingEntity worker, @Nullable ServerPlayer recipient,
	                               UUID supervisorId, ItemStack gift) {
		if (recipient != null) {
			var inventory = recipient.getInventory();
			if ((inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(gift) >= 0) && inventory.add(gift)) {
				return true;
			}
		}
		var drop = new ItemEntity(level, worker.getX(), worker.getY(), worker.getZ(), gift);
		drop.setDefaultPickUpDelay();
		drop.setTarget(supervisorId);
		return level.addFreshEntity(drop);
	}

	static boolean settle(MinecraftServer server, FacilitySavedData data, WorkSession session,
	                      @Nullable LivingEntity worker, long gameTime, boolean poweredSuppressor) {
		return settle(server, data, session, worker, gameTime, poweredSuppressor, Phase.COMPLETED);
	}

	private static boolean settle(MinecraftServer server, FacilitySavedData data, WorkSession session,
	                              @Nullable LivingEntity worker, long gameTime, boolean poweredSuppressor, Phase phase) {
		var before = data.specimen(session.facility, session.specimen);
		if (!data.trySettleWork(session.facility, session.unit, session.specimen, session.expected.claimVersion(),
				session.positive(), session.counterDelta(), gameTime, poweredSuppressor,
				phase == Phase.COMPLETED ? session.worker : null)) {
			return false;
		}

		session.grow();
		data.specimen(session.facility, session.specimen).ifPresent(specimen -> {
			if (!specimen.definition().equals(session.expected.definition())) {
				ContainmentEvents.rebindConvertedSpecimen(server, session.facility, specimen);
			}
			var context = new AbnormalityTrait.Context(server, session.facility, session.specimen, specimen, worker);
			session.definition.traits().forEach(trait -> trait.onWorkComplete(context));
			if (specimen.qliphoth() == 0 && before.filter(previous -> previous.qliphoth() > 0).isPresent()) {
				session.definition.traits().forEach(trait -> trait.onCounterZero(context));
				if (data.specimen(session.facility, session.specimen).filter(current -> current.qliphoth() == 0).isPresent()
						&& data.triggerBreach(session.specimen, gameTime)) {
					ContainmentEvents.onBreach(server, session.specimen);
				}
			}
		});
		return true;
	}

	private static @Nullable LivingEntity resolveWorker(MinecraftServer server, WorkSession session) {
		if (session.worker.equals(session.supervisor)) {
			return server.getPlayerList().getPlayer(session.worker);
		}
		var level = server.getLevel(session.core.dimension());
		return level != null && level.getEntity(session.worker) instanceof FacilityEmployee employee ? employee : null;
	}

	private static void send(LivingEntity player, WorkSession session, Phase phase, @Nullable LivingEntity target) {
		if (player instanceof ServerPlayer worker) {
			var snapshot = session.snapshot(phase, target);
			if (session.confirmHudSnapshot(snapshot)) {
				ContainmentSync.work(worker, snapshot);
			}
		}
	}

	private static Map<UUID, WorkSession> sessions(MinecraftServer server) {
		var sessions = SERVERS.get(server);
		return sessions == null ? Map.of() : sessions;
	}

	private static ContainmentCoreBlockEntity coreAt(ServerLevel level, GlobalPos position, UUID unit) {
		return position != null && position.dimension().equals(level.dimension()) && level.isLoaded(position.pos())
				&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core && unit.equals(core.unitId())
				? core : null;
	}

	private static boolean validRoom(ContainmentRoomSnapshot room, LivingEntity player, @Nullable LivingEntity target) {
		return sealed(room.status()) && room.interiorPositions().contains(player.blockPosition())
				&& (target == null || room.interiorPositions().contains(target.blockPosition()));
	}

	private static boolean validSpecimen(FacilitySavedData data, WorkSession session,
	                                     @Nullable ContainmentCoreBlockEntity core, @Nullable LivingEntity target) {
		var specimen = data.specimen(session.facility, session.specimen).orElse(null);
		return core != null && Objects.equals(core.facilityId(), session.facility)
				&& Objects.equals(core.specimenId(), session.specimen) && specimen != null
				&& specimen.state() == SpecimenState.CONTAINED && specimen.claimVersion() == session.expected.claimVersion()
				&& specimen.unitId().filter(session.unit::equals).isPresent()
				&& specimen.unit().filter(session.core::equals).isPresent()
				&& (session.definition.entityType().isEmpty() ? specimen.entity().isEmpty() : target != null);
	}

	static boolean allowedQueueRange(LivingEntity worker, Set<BlockPos> doors) {
		return worker instanceof FacilityEmployee || doors.stream().anyMatch(door -> worker.distanceToSqr(door.getCenter()) <= QUEUE_RANGE_SQUARED);
	}

	private static boolean openDoorNear(LivingEntity player, Set<BlockPos> doors) {
		for (var position : doors) {
			if (player.distanceToSqr(position.getCenter()) > 9 || !player.level().isLoaded(position)) {
				continue;
			}
			var state = player.level().getBlockState(position);
			if (state.getBlock() instanceof IContainmentDoorBlock door && door.isOpen(player.level(), position, state)) {
				return true;
			}
		}
		return false;
	}

	private static boolean sealed(ContainmentRoomStatus status) {
		return status == ContainmentRoomStatus.SEALED_STABLE || status == ContainmentRoomStatus.SEALED_UNSTABLE;
	}

	private static @Nullable LivingEntity target(ServerLevel level, WorkSession session) {
		var target = session.expected.entity().map(level::getEntity).orElse(null);
		return target instanceof LivingEntity living && living.isAlive() ? living : null;
	}
}
