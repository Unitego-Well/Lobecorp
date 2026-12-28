package org.unitego.lobecorp.config.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.unitego.lobecorp.registry.translation.ClientConfigTranslationKeys;

/// 客户端 HUD 显示开关；不改变服务端伤害、护盾或玩家状态。
public class PlayerHudConfig {
	public static final String PLAYER_HUD_STYLE_TRANSLATION = ClientConfigTranslationKeys.HUD_STYLE_PREFIX;
	public static final ModConfigSpec.EnumValue<HudStyle> TIMER_STYLE;

	static {
		synchronized (ClientConfig.class) {
			var builder = ClientConfig.section("hud", ClientConfigTranslationKeys.HUD);
			builder.translation(ClientConfigTranslationKeys.HUD_EVENTS).push("events");
			builder.translation(ClientConfigTranslationKeys.HUD_EVENTS_MIDNIGHT_CLEANUP).push("midnight_cleanup");
			TIMER_STYLE = builder.comment("深夜清扫计时器样式，统一控制框、数字精灵与相对布局。")
					.translation(ClientConfigTranslationKeys.HUD_TIMER_STYLE)
					.defineEnum("timerStyle", HudStyle.DEFAULT);
			builder.pop(3);
		}
	}

	public static void init() {
	}
}
