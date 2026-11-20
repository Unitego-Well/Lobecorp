package org.unitego.lobecorp.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderGuiEvent.Post;
import org.unitego.lobecorp.client.horde.HordeClient;
import org.unitego.lobecorp.config.client.HordeVisualConfig;

/// 仅在玩家开启浪潮统计叠层时读取当前批次与事件。
public class RuntimeOverlayHud {
	public static void render(Post event) {
		if (!HordeVisualConfig.STATISTICS.get()) {
			return;
		}

		var minecraft = Minecraft.getInstance();
		if (minecraft.level != null && minecraft.screen == null) {
			event.getGuiGraphics().text(minecraft.font, Component.literal(HordeClient.statistics()), 8, 8, -1, false);
		}
	}
}
