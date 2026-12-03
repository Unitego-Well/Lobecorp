package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.work.WorkRetaliation;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.item.component.BorrowedToolData;
import org.unitego.lobecorp.world.item.tool.BorrowedAbnormalityToolItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ToolBehavior {
	private static final Map<MinecraftServer, Map<UUID, EntityStateTags.Lease>> LEASES = new HashMap<>();

	public enum Mode {
		INSTANT, CHANNELLED, BORROWED
	}

	private final Mode mode;
	private final long duration;
	private final @Nullable Identifier stateTag;
	private final AbnormalityTrait interaction;

	public ToolBehavior(Mode mode, long duration, @Nullable Identifier stateTag, AbnormalityTrait interaction) {
		this.mode = Objects.requireNonNull(mode);
		if (duration < 0 || mode != Mode.INSTANT && duration == 0) {
			throw new IllegalArgumentException("Invalid tool duration");
		}
		this.duration = duration;
		this.stateTag = stateTag;
		this.interaction = Objects.requireNonNull(interaction);
	}

	public Mode mode() {
		return mode;
	}

	public boolean use(ServerPlayer player, UUID facility, UUID specimenId, SpecimenData specimen) {
		var server = player.level().getServer();
		var ledger = FacilitySavedData.get(server);
		var definition = ledger.definition(specimen).orElse(null);
		var current = specimen.behavior();
		long now = server.overworld().getGameTime();
		if (definition == null || specimen.state() != SpecimenState.CONTAINED || !player.isAlive() || player.isSpectator()) {
			return false;
		}
		if (mode == Mode.CHANNELLED && !insideSpecimenRoom(player, specimen)) {
			return false;
		}
		if (current.holder().isPresent()) {
			return current.holder().filter(player.getUUID()::equals).isPresent()
					&& finish(ledger, server, facility, specimenId, specimen, definition, player, true);
		}
		if (mode == Mode.INSTANT && current.version() > 0 && current.started() == now) {
			return false;
		}
		var next = new SpecimenBehaviorState(mode == Mode.INSTANT ? Optional.empty() : Optional.of(player.getUUID()),
				Math.incrementExact(current.version()), now);
		var token = new BorrowedToolData(facility, specimenId, next.version());
		if (mode == Mode.BORROWED && player.getInventory().getFreeSlot() < 0) {
			return false;
		}
		var borrowed = mode == Mode.BORROWED ? BorrowedAbnormalityToolItem.create(token) : null;
		if (!ledger.tryTransitionSpecimen(facility, specimenId, specimen.state(), specimen.claimVersion(), specimen.withBehavior(next))) {
			return false;
		}
		if (mode == Mode.INSTANT) {
			reward(server, facility, specimenId, specimen.withBehavior(next), definition, player, 0);
		} else {
			if (borrowed != null) {
				player.getInventory().add(borrowed);
			}
			retain(server, specimenId, player);
		}
		return true;
	}

	public static void tick(MinecraftServer server, @Nullable UUID departing) {
		var ledger = FacilitySavedData.get(server);
		var held = ledger.heldTools();
		var leases = LEASES.get(server);
		if (leases != null && departing == null) {
			for (var specimenId : List.copyOf(leases.keySet())) {
				if (!held.contains(specimenId)) {
					release(server, specimenId);
				}
			}
		}
		for (var specimenId : held) {
			var facilityId = ledger.findSpecimenFacility(specimenId).orElseThrow();
			var specimen = ledger.specimen(facilityId, specimenId).orElseThrow();
			var holder = specimen.behavior().holder().orElseThrow();
			if (departing != null && !departing.equals(holder)) {
				continue;
			}
			var player = server.getPlayerList().getPlayer(holder);
			var definition = ledger.definition(specimen).orElse(null);
			var tool = definition == null ? null : definition.toolBehavior().orElse(null);
			if (tool == null) {
				ledger.tryTransitionSpecimen(facilityId, specimenId, specimen.state(), specimen.claimVersion(),
						specimen.withBehavior(specimen.behavior().clearHolder()));
				release(server, specimenId);
			} else if (departing != null || !tool.valid(ledger, server, facilityId, specimenId, specimen, player)) {
				tool.finish(ledger, server, facilityId, specimenId, specimen, definition, player, false);
			} else {
				tool.retain(server, specimenId, player);
			}
		}
	}

	public static void clear(MinecraftServer server) {
		var leases = LEASES.remove(server);
		if (leases != null) {
			leases.values().forEach(EntityStateTags.Lease::close);
		}
	}

	private boolean valid(FacilitySavedData ledger, MinecraftServer server, UUID facility, UUID specimenId,
	                      SpecimenData specimen, @Nullable ServerPlayer player) {
		return player != null && player.isAlive() && !player.isSpectator()
				&& specimen.state() == SpecimenState.CONTAINED
				&& ledger.facility(facility).filter(FacilitySavedData.Facility::shiftActive).isPresent()
				&& server.overworld().getGameTime() - specimen.behavior().started() < duration
				&& specimen.unit().filter(position -> position.dimension().equals(player.level().dimension())
				&& player.level().isLoaded(position.pos())).isPresent()
				&& (mode != Mode.CHANNELLED || insideSpecimenRoom(player, specimen))
				&& (mode != Mode.BORROWED || borrowedSlot(player,
				new BorrowedToolData(facility, specimenId, specimen.behavior().version())) >= 0);
	}

	private static boolean insideSpecimenRoom(ServerPlayer player, SpecimenData specimen) {
		var level = player.level();
		return specimen.unit().filter(position -> position.dimension().equals(level.dimension())
				&& level.isLoaded(position.pos())
				&& level.getBlockEntity(position.pos()) instanceof ContainmentCoreBlockEntity core
				&& core.containsInterior(level, player.blockPosition())).isPresent();
	}

	private boolean finish(FacilitySavedData ledger, MinecraftServer server, UUID facility, UUID specimenId,
	                       SpecimenData specimen, AbnormalityDefinition definition, @Nullable ServerPlayer player,
	                       boolean voluntary) {
		boolean reward = voluntary && valid(ledger, server, facility, specimenId, specimen, player)
				&& server.overworld().getGameTime() > specimen.behavior().started();
		if (voluntary && !reward) {
			return false;
		}
		var next = specimen.withBehavior(specimen.behavior().clearHolder());
		if (!ledger.tryTransitionSpecimen(facility, specimenId, specimen.state(), specimen.claimVersion(), next)) {
			return false;
		}
		release(server, specimenId);
		if (player != null) {
			if (mode == Mode.BORROWED) {
				var token = new BorrowedToolData(facility, specimenId, specimen.behavior().version());
				for (int slot = borrowedSlot(player, token); slot >= 0; slot = borrowedSlot(player, token)) {
					player.getInventory().getItem(slot).shrink(1);
				}
			}
			if (reward) {
				reward(server, facility, specimenId, next, definition, player,
						server.overworld().getGameTime() - specimen.behavior().started());
			} else if (player.isAlive()) {
				var target = specimen.entity().map(player.level()::getEntity).orElse(null);
				WorkRetaliation.apply(player, target instanceof LivingEntity living ? living : null, definition.retaliationDamage());
			}
		}
		return true;
	}

	private void reward(MinecraftServer server, UUID facility, UUID specimenId, SpecimenData specimen,
	                    AbnormalityDefinition definition, ServerPlayer player, long elapsedTicks) {
		var context = new AbnormalityTrait.Context(server, facility, specimenId, specimen, player, elapsedTicks);
		interaction.onInteract(context);
		definition.traits().forEach(trait -> trait.onInteract(context));
	}

	private void retain(MinecraftServer server, UUID specimenId, ServerPlayer player) {
		if (stateTag != null) {
			LEASES.computeIfAbsent(server, ignored -> new HashMap<>())
					.computeIfAbsent(specimenId, ignored -> EntityStateTags.retain(player, stateTag));
		}
	}

	private static void release(MinecraftServer server, UUID specimenId) {
		var leases = LEASES.get(server);
		if (leases != null) {
			var lease = leases.remove(specimenId);
			if (lease != null) {
				lease.close();
			}
		}
	}

	private static int borrowedSlot(ServerPlayer player, BorrowedToolData token) {
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (token.equals(inventory.getItem(slot).get(LcDataComponents.BORROWED_ABNORMALITY_TOOL.get()))) {
				return slot;
			}
		}
		return -1;
	}
}
