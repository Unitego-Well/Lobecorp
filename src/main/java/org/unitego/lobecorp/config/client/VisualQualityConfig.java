package org.unitego.lobecorp.config.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.unitego.lobecorp.registry.translation.ClientConfigTranslationKeys;

import java.util.List;

/// 仅客户端的视觉预算；不改变服务端技能、碰撞或动画时间。
public class VisualQualityConfig {
	public static final ModConfigSpec.BooleanValue ANIMATIONS;
	public static final ModConfigSpec.DoubleValue HYSTERESIS;
	public static final ModConfigSpec.DoubleValue ANIMATION_NEAR, ANIMATION_FAR;
	public static final ModConfigSpec.IntValue MEDIUM_FPS, FAR_FPS;
	public static final ModConfigSpec.ConfigValue<List<? extends String>> ANIMATION_EXEMPT, CONTROLLER_EXEMPT;

	static {
		synchronized (ClientConfig.class) {
			var b = ClientConfig.section("visualQuality", ClientConfigTranslationKeys.VISUAL_QUALITY);
			b.translation(ClientConfigTranslationKeys.VISUAL_QUALITY_ANIMATIONS).push("animations");
			ANIMATIONS = b.comment("只对通过工具方法显式接入的本模组实体控制器降低姿态采样率；事件继续推进。").translation(ClientConfigTranslationKeys.VISUAL_QUALITY_ENABLED).define("enabled", true);
			ANIMATION_NEAR = b.translation(ClientConfigTranslationKeys.VISUAL_QUALITY_NEAR_DISTANCE).defineInRange("nearDistance", 50d, 0d, 4096d);
			ANIMATION_FAR = b.translation(ClientConfigTranslationKeys.VISUAL_QUALITY_FAR_DISTANCE).defineInRange("farDistance", 80d, 1d, 8192d);
			MEDIUM_FPS = b.translation(ClientConfigTranslationKeys.VISUAL_QUALITY_MEDIUM_SAMPLE_FPS).defineInRange("mediumSampleFps", 30, 1, 240);
			FAR_FPS = b.translation(ClientConfigTranslationKeys.VISUAL_QUALITY_FAR_SAMPLE_FPS).defineInRange("farSampleFps", 12, 1, 240);
			ANIMATION_EXEMPT = b.comment("不降帧的实体注册ID。").translation(ClientConfigTranslationKeys.VISUAL_QUALITY_EXEMPT_ENTITIES).defineListAllowEmpty("exemptEntities", List.of(), () -> "", v -> v instanceof String);
			CONTROLLER_EXEMPT = b.comment("不降帧的控制器名称。").translation(ClientConfigTranslationKeys.VISUAL_QUALITY_EXEMPT_CONTROLLERS).defineListAllowEmpty("exemptControllers", List.of(), () -> "", v -> v instanceof String);
			b.pop();
			HYSTERESIS = b.comment("距离档位恢复迟滞，单位格。").translation(ClientConfigTranslationKeys.VISUAL_QUALITY_DISTANCE_HYSTERESIS).defineInRange("distanceHysteresis", 4d, 0d, 128d);
			b.pop();
		}

	}

	public static void init() {
	}
}
