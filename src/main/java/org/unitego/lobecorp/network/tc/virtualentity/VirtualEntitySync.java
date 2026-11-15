package org.unitego.lobecorp.network.tc.virtualentity;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityLevelData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;

public interface VirtualEntitySync {
	static void send(ServerLevel level, VirtualEntityLevelData data) {
		if (level.players().isEmpty()) {
			data.observers().clear();
			return;
		}
		var connected = new HashSet<UUID>();
		for (var player : level.players()) {
			connected.add(player.getUUID());
			var known = data.observers().computeIfAbsent(player.getUUID(), _ -> new Long2LongOpenHashMap());
			var updates = new ArrayList<VirtualEntityStatePayload.State>();
			var removed = new ArrayList<Long>();
			for (var entity : data.entities().values()) {
				if (!entity.type().synchronizedState() || entity.isRemoved() || player.position().distanceToSqr(entity.position())
						> (double) entity.type().trackingRange() * entity.type().trackingRange()) {
					continue;
				}
				if (known.getOrDefault(entity.id(), -1L) != entity.revision()) {
					if (!known.containsKey(entity.id()) || !(entity instanceof DynamicVirtualEntity)
							|| level.getGameTime() % 5 == 0) {
						updates.add(VirtualEntityStatePayload.State.of(entity));
					}
				}
			}
			for (long id : known.keySet()) {
				var entity = data.entities().get(id);
				if (entity == null || !entity.type().synchronizedState() || entity.isRemoved() || player.position().distanceToSqr(entity.position())
						> (double) entity.type().trackingRange() * entity.type().trackingRange()) {
					removed.add(id);
				}
			}
			if (!updates.isEmpty() || !removed.isEmpty()) {
				PacketDistributor.sendToPlayer(player, new VirtualEntityStatePayload(level.dimension().identifier(),
						level.getGameTime(), updates, removed));
				removed.forEach(known::remove);
				for (var state : updates) {
					known.put(state.id(), data.entities().get(state.id()).revision());
				}
			}
		}
		data.observers().keySet().retainAll(connected);
	}
}
