package org.unitego.lobecorp.client.hitbox;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.HitboxDebugSubscriptionPayload;
import org.unitego.lobecorp.registry.client.entity.LcDebugEntries;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

public class ClientHitboxDebugSubscription {
	private static @Nullable ClientLevel level;
	private static @Nullable LocalPlayer player;
	private static boolean enabled;
	private static int requestId;

	public static void acceptConfirmation(HitboxDebugSubscriptionPayload payload, IPayloadContext context) {
		if (payload.enabled() && context.player().level() instanceof ClientLevel currentLevel
				&& currentLevel.dimension().equals(payload.dimension())) {
			currentLevel.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).acceptClientDebugReset(payload.requestId());
		}
	}

	public static void tick(Minecraft minecraft) {
		var currentLevel = minecraft.level;
		var currentPlayer = minecraft.player;
		if (level != currentLevel || player != currentPlayer) {
			clear();
			level = currentLevel;
			player = currentPlayer;
		}

		if (currentLevel == null || currentPlayer == null || minecraft.getConnection() == null) {
			return;
		}

		boolean showHitboxes = LcDebugEntries.isEnabled(DebugScreenEntries.ENTITY_HITBOXES)
				|| LcDebugEntries.isEnabled(LcDebugEntries.SKILL_EFFECT_ENTITIES);
		if (showHitboxes == enabled) {
			return;
		}

		var data = currentLevel.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA);
		if (showHitboxes) {
			data.awaitClientDebugReset(++requestId);
		} else {
			data.clearClientDebug();
		}

		ClientPacketDistributor.sendToServer(
				new HitboxDebugSubscriptionPayload(currentLevel.dimension(), showHitboxes, requestId));
		enabled = showHitboxes;
	}

	public static void unload(ClientLevel unloadedLevel) {
		if (level == unloadedLevel) {
			clear();
		}
	}

	public static void clear() {
		var currentLevel = level;
		if (currentLevel != null && currentLevel.hasData(LcAttachmentTypes.HITBOX_LEVEL_DATA)) {
			currentLevel.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).clearClientDebug();
		}

		level = null;
		player = null;
		enabled = false;
	}
}
