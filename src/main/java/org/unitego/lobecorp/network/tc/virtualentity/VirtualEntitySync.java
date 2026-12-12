package org.unitego.lobecorp.network.tc.virtualentity;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.conductor.world.ConductorView;
import org.unitego.lobecorp.network.tc.animation.LcAnimationSync;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.ParadiseSpikeEffect;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponShotEffect;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHost;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityLevelData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;

public interface VirtualEntitySync {
	static void send(ServerLevel level, VirtualEntityLevelData data) {
		if (level.players().isEmpty()) {
			data.observers().clear();
			return;
		}
		var connected = Collections.newSetFromMap(new IdentityHashMap<ServerPlayer, Boolean>());
		for (var player : level.players()) {
			connected.add(player);
			var known = data.observers().computeIfAbsent(player, _ -> new Long2ObjectOpenHashMap<>());
			var updates = new ArrayList<VirtualEntityStatePayload.Update>();
			var removed = new ArrayList<Long>();
			for (var entity : data.entities().values()) {
				if (!visibleTo(player, entity)) {
					continue;
				}
				var previous = known.get(entity.id());
				if (previous == null || previous.stateRevision() != entity.stateRevision()) {
					updates.add(VirtualEntityStatePayload.State.of(entity, previous == null
							|| previous.appearanceRevision() != entity.appearanceRevision()));
				} else if (previous.revision() != entity.revision() && level.getGameTime() % 5 == 0) {
					updates.add(VirtualEntityStatePayload.PoseUpdate.of(entity));
				}
			}
			for (long id : known.keySet()) {
				var entity = data.entities().get(id);
				if (entity == null || !visibleTo(player, entity)) {
					removed.add(id);
				}
			}
			if (!updates.isEmpty() || !removed.isEmpty()) {
				PacketDistributor.sendToPlayer(player, new VirtualEntityStatePayload(level.dimension().identifier(),
						level.getGameTime(), updates, removed));
				removed.forEach(known::remove);
				for (var state : updates) {
					var entity = data.entities().get(state.id());
					known.put(state.id(), new VirtualEntityLevelData.Observation(
							entity.revision(), entity.stateRevision(), entity.appearanceRevision()));
				}
			}
		}
		data.observers().keySet().retainAll(connected);
	}

	static boolean visibleTo(ServerPlayer player, VirtualEntity entity) {
		return entity.type().synchronizedState() && trackedBy(player, entity);
	}

	static void untrack(ServerPlayer player, Entity owner) {
		if (player == owner || !owner.level().hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			return;
		}

		var data = VirtualEntities.data(owner.level());
		var known = data.observers().get(player);
		if (known == null || known.isEmpty()) {
			return;
		}

		var host = IVirtualEntityHost.entity(owner);
		var removed = new ArrayList<Long>();
		for (long id : known.keySet()) {
			for (var entity = data.entities().get(id); entity != null; entity = entity.host().parent()) {
				if (observedByConductor(player, entity)) {
					break;
				}
				if (host.equals(entity.host())) {
					removed.add(id);
					break;
				}
			}
		}

		if (!removed.isEmpty()) {
			PacketDistributor.sendToPlayer(player, new VirtualEntityStatePayload(owner.level().dimension().identifier(),
					owner.level().getGameTime(), List.of(), removed));
			removed.forEach(known::remove);
		}
	}

	static boolean trackedBy(ServerPlayer player, VirtualEntity entity) {
		if (entity.isRemoved() || !entity.host().isAvailable(entity)) {
			return false;
		}
		if (observedByConductor(player, entity)) {
			return true;
		}
		if (player.position().distanceToSqr(entity.position())
				> (double) entity.type().trackingRange() * entity.type().trackingRange()) {
			return false;
		}

		var chunk = ChunkPos.containing(BlockPos.containing(entity.position()));
		if (!player.getChunkTrackingView().contains(chunk.x(), chunk.z(), false)) {
			return false;
		}

		if (entity.host() instanceof IVirtualEntityHost.EntityHost host) {
			var owner = host.resolve();
			if (owner == null || !LcAnimationSync.isTrackingOrSelf(player, owner)) {
				return false;
			}
		}

		var parent = entity.host().parent();
		return parent == null || trackedBy(player, parent);
	}

	private static boolean observedByConductor(ServerPlayer player, VirtualEntity entity) {
		return (entity instanceof WeaponShotEffect || entity instanceof ParadiseSpikeEffect)
				&& ConductorView.observes(player, entity.position());
	}
}
