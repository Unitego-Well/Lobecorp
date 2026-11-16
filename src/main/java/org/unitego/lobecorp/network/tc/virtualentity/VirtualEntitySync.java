package org.unitego.lobecorp.network.tc.virtualentity;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHost;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityLevelData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;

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
			var updates = new ArrayList<VirtualEntityStatePayload.State>();
			var removed = new ArrayList<Long>();
			for (var entity : data.entities().values()) {
				if (!visibleTo(player, entity)) {
					continue;
				}
				var previous = known.get(entity.id());
				if (previous == null || previous.revision() != entity.revision()
						&& (previous.stateRevision() != entity.stateRevision() || level.getGameTime() % 5 == 0)) {
					updates.add(VirtualEntityStatePayload.State.of(entity));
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
					known.put(state.id(), new VirtualEntityLevelData.Observation(entity.revision(), entity.stateRevision()));
				}
			}
		}
		data.observers().keySet().retainAll(connected);
	}

	static boolean visibleTo(ServerPlayer player, VirtualEntity entity) {
		return entity.type().synchronizedState() && trackedBy(player, entity);
	}

	static boolean trackedBy(ServerPlayer player, VirtualEntity entity) {
		if (entity.isRemoved() || !entity.host().isAvailable(entity)
				|| player.position().distanceToSqr(entity.position())
				> (double) entity.type().trackingRange() * entity.type().trackingRange()) {
			return false;
		}

		var chunk = ChunkPos.containing(BlockPos.containing(entity.position()));
		if (!player.getChunkTrackingView().contains(chunk.x(), chunk.z(), false)) {
			return false;
		}

		if (entity.host() instanceof IVirtualEntityHost.EntityHost host) {
			var owner = host.resolve();
			if (owner == null) {
				return false;
			}
			if (owner != player && owner.distanceToSqr(player)
					> Math.pow(owner.getType().clientTrackingRange() * 16.0, 2)) {
				return false;
			}
		}

		var parent = entity.host().parent();
		return parent == null || trackedBy(player, parent);
	}
}
