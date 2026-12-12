package org.unitego.lobecorp.events;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.EntitySkillSyncPayload;
import org.unitego.lobecorp.network.tc.WarpAnchorRiftPayload;
import org.unitego.lobecorp.network.tc.animation.LcAnimationSync;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntitySync;
import org.unitego.lobecorp.util.conductor.ConductorAttachmentUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillDataSyncUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.state.EntityStateSync;
import org.unitego.lobecorp.world.hitbox.HitboxDebugSync;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class EntityDataSyncEvents {
	@SubscribeEvent
	public static void onStartTracking(PlayerEvent.StartTracking event) {
		ContainmentEvents.onStartTracking(event);
		if (event.getEntity() instanceof ServerPlayer player) {
			LcAnimationSync.track(player, event.getTarget());
			if (event.getTarget() instanceof ServerPlayer user) {
				WarpAnchorRiftPayload.syncTracking(player, user);
			}

			if (event.getTarget() instanceof LivingEntity entity) {
				EntityStateSync.sendBaseline(player, entity);
				sendInitial(player, entity);
			}
		}
	}

	@SubscribeEvent
	public static void onStopTracking(PlayerEvent.StopTracking event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			LcAnimationSync.untrack(player, event.getTarget());
			VirtualEntitySync.untrack(player, event.getTarget());
		}
	}

	public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
		sendSelf(event);
	}

	@SubscribeEvent
	public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			HitboxDebugSync.clear(player);
		}

		sendSelf(event);
	}

	@SubscribeEvent
	public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		ContainmentEvents.onDimensionChange(event);
		if (event.getEntity() instanceof ServerPlayer player) {
			HitboxDebugSync.clear(player);
		}

		sendSelf(event);
	}

	private static void sendSelf(PlayerEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			sendInitial(player, player);
		}
	}

	private static void sendInitial(ServerPlayer player, LivingEntity entity) {
		EntitySkillDataSyncUtil.sendInitial(player, entity);
		for (var runtime : EntitySkillUtil.getActiveSkills(entity)) {
			PacketDistributor.sendToPlayer(player,
					EntitySkillSyncPayload.snapshot(runtime,
							EntitySkillSyncPayload.Callback.SNAPSHOT));
		}
		ConductorAttachmentUtil.sendInitial(player, entity);
	}
}
