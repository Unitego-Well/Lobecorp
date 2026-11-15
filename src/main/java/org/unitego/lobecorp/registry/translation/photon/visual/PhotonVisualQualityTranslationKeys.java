package org.unitego.lobecorp.registry.translation.photon.visual;

import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.registry.translation.TranslationRegistry;

/// 设置页仅翻译显示文本；配置路径继续用于草稿、校验与持久化。
public interface PhotonVisualQualityTranslationKeys {
	String PREFIX = "settings.lobecorp.visual_quality.";
	String NAVIGATION = PREFIX + "navigation.";

	String DEFAULT_VALUE_TEXT = TranslationRegistry.register(PREFIX + "default",
			"Default: %s", "默认值：%s");
	String RANGE_TEXT = TranslationRegistry.register(PREFIX + "range",
			"Range: %s - %s", "取值范围：%s ～ %s");
	String EMPTY_TEXT = TranslationRegistry.register(PREFIX + "empty",
			"Empty", "空");
	String NAVIGATION_APPEARANCE = TranslationRegistry.register(NAVIGATION + "appearance",
			"Appearance", "外观");
	String NAVIGATION_BEHAVIOR = TranslationRegistry.register(NAVIGATION + "behavior",
			"Behavior", "行为");
	String NAVIGATION_KEYMAP = TranslationRegistry.register(NAVIGATION + "keymap",
			"Keymap", "快捷键");
	String GROUP_EFFECTS = TranslationRegistry.register(group("effects"),
			"World effects", "世界特效");
	String GROUP_ANIMATIONS = TranslationRegistry.register(group("animations"),
			"Entity animations", "实体动画");
	String GROUP_ADAPTATION = TranslationRegistry.register(group("adaptation"),
			"Adaptive response", "自适应响应");
	String GROUP_GENERAL = TranslationRegistry.register(group("general"),
			"General", "通用");

	String EFFECTS_ENABLED = TranslationRegistry.register(label("effects.enabled"),
			"Reduce effect detail", "启用特效降级");
	String EFFECTS_ENABLED_TOOLTIP = TranslationRegistry.register(description("effects.enabled"),
			"Reduce effect density with distance in the world. Editor previews keep full detail.", "按世界距离降低特效密度，编辑器预览保持完整精度。");
	String EFFECTS_NEAR_DISTANCE = TranslationRegistry.register(label("effects.nearDistance"),
			"Near distance (blocks)", "近距离阈值（格）");
	String EFFECTS_NEAR_DISTANCE_TOOLTIP = TranslationRegistry.register(description("effects.nearDistance"),
			"Distance where effect density starts decreasing.", "开始降低特效密度的距离，单位为格。");
	String EFFECTS_FAR_DISTANCE = TranslationRegistry.register(label("effects.farDistance"),
			"Far distance (blocks)", "远距离阈值（格）");
	String EFFECTS_FAR_DISTANCE_TOOLTIP = TranslationRegistry.register(description("effects.farDistance"),
			"Distance where minimum density is reached; never lower than the near distance.", "达到最低密度的距离，实际不小于近距离阈值。");
	String EFFECTS_MINIMUM_DENSITY = TranslationRegistry.register(label("effects.minimumDensity"),
			"Minimum density", "最低粒子密度");
	String EFFECTS_MINIMUM_DENSITY_TOOLTIP = TranslationRegistry.register(description("effects.minimumDensity"),
			"Minimum fraction of particle births. Fractional births carry forward instead of forming bursts.", "最低粒子出生比例；小数余量连续累计，避免集中补发。");
	String EFFECTS_ADAPT_TO_VISIBLE_LOAD = TranslationRegistry.register(label("effects.adaptToVisibleLoad"),
			"Adapt to visible load", "按可见负载降级");
	String EFFECTS_ADAPT_TO_VISIBLE_LOAD_TOOLTIP = TranslationRegistry.register(description("effects.adaptToVisibleLoad"),
			"Reduce density when visible effects exceed the workload budget.", "可见特效超过负载预算时，动态降低粒子密度。");
	String EFFECTS_VISIBLE_WORK_BUDGET = TranslationRegistry.register(label("effects.visibleWorkBudget"),
			"Visible workload budget", "可见负载预算");
	String EFFECTS_VISIBLE_WORK_BUDGET_TOOLTIP = TranslationRegistry.register(description("effects.visibleWorkBudget"),
			"Estimated visible particle count plus model triangle count.", "以可见粒子数量和模型三角形数量估算负载。");
	String EFFECTS_EXEMPT_EMITTERS = TranslationRegistry.register(label("effects.exemptEmitters"),
			"Exempt emitter names", "免降级的发射器");
	String EFFECTS_EXEMPT_EMITTERS_TOOLTIP = TranslationRegistry.register(description("effects.exemptEmitters"),
			"Comma-separated exact internal emitter names. Parent exemptions apply to spawned children.", "以英文逗号分隔发射器内部名称，精确匹配；父发射器的豁免传递给子实例。");

	String ANIMATIONS_ENABLED = TranslationRegistry.register(label("animations.enabled"),
			"Reduce animation sampling", "启用动画降采样");
	String ANIMATIONS_ENABLED_TOOLTIP = TranslationRegistry.register(description("animations.enabled"),
			"Only explicitly opted-in mod entity controllers reduce pose sampling. Events keep running.", "仅对显式接入的本模组实体控制器降低姿态采样率，关键帧事件继续推进。");
	String ANIMATIONS_NEAR_DISTANCE = TranslationRegistry.register(label("animations.nearDistance"),
			"Near distance (blocks)", "中档起始距离（格）");
	String ANIMATIONS_NEAR_DISTANCE_TOOLTIP = TranslationRegistry.register(description("animations.nearDistance"),
			"Distance where the medium animation sampling rate starts.", "达到此距离后使用中距离动画采样率，单位为格。");
	String ANIMATIONS_FAR_DISTANCE = TranslationRegistry.register(label("animations.farDistance"),
			"Far distance (blocks)", "远档起始距离（格）");
	String ANIMATIONS_FAR_DISTANCE_TOOLTIP = TranslationRegistry.register(description("animations.farDistance"),
			"Distance where the far animation sampling rate starts.", "达到此距离后使用远距离动画采样率，单位为格。");
	String ANIMATIONS_MEDIUM_SAMPLE_FPS = TranslationRegistry.register(label("animations.mediumSampleFps"),
			"Medium sampling FPS", "中距离采样帧率");
	String ANIMATIONS_MEDIUM_SAMPLE_FPS_TOOLTIP = TranslationRegistry.register(description("animations.mediumSampleFps"),
			"Pose samples per second at medium distance.", "中距离每秒采样的动画姿态数量。");
	String ANIMATIONS_FAR_SAMPLE_FPS = TranslationRegistry.register(label("animations.farSampleFps"),
			"Far sampling FPS", "远距离采样帧率");
	String ANIMATIONS_FAR_SAMPLE_FPS_TOOLTIP = TranslationRegistry.register(description("animations.farSampleFps"),
			"Pose samples per second at far distance.", "远距离每秒采样的动画姿态数量。");
	String ANIMATIONS_EXEMPT_ENTITIES = TranslationRegistry.register(label("animations.exemptEntities"),
			"Exempt entity IDs", "免降采样的实体");
	String ANIMATIONS_EXEMPT_ENTITIES_TOOLTIP = TranslationRegistry.register(description("animations.exemptEntities"),
			"Comma-separated full entity registry IDs.", "以英文逗号分隔完整实体注册 ID，列表中的实体不降低动画采样率。");
	String ANIMATIONS_EXEMPT_CONTROLLERS = TranslationRegistry.register(label("animations.exemptControllers"),
			"Exempt controller names", "免降采样的控制器");
	String ANIMATIONS_EXEMPT_CONTROLLERS_TOOLTIP = TranslationRegistry.register(description("animations.exemptControllers"),
			"Comma-separated exact animation controller names.", "以英文逗号分隔控制器名称，列表中的控制器不降低动画采样率。");

	String ADAPTATION_REDUCE_SECONDS = TranslationRegistry.register(label("adaptation.reduceSeconds"),
			"Reduction response (s)", "降低响应时间（秒）");
	String ADAPTATION_REDUCE_SECONDS_TOOLTIP = TranslationRegistry.register(description("adaptation.reduceSeconds"),
			"Response time for reducing detail when the workload exceeds the budget.", "负载超过预算时降低精细度的响应时间，单位为秒。");
	String ADAPTATION_RECOVER_SECONDS = TranslationRegistry.register(label("adaptation.recoverSeconds"),
			"Recovery response (s)", "恢复响应时间（秒）");
	String ADAPTATION_RECOVER_SECONDS_TOOLTIP = TranslationRegistry.register(description("adaptation.recoverSeconds"),
			"Response time for restoring detail after the workload drops.", "负载下降后恢复精细度的响应时间，单位为秒。");
	String DISTANCE_HYSTERESIS = TranslationRegistry.register(label("distanceHysteresis"),
			"Distance hysteresis (blocks)", "距离恢复迟滞（格）");
	String DISTANCE_HYSTERESIS_TOOLTIP = TranslationRegistry.register(description("distanceHysteresis"),
			"Extra distance required before returning to a finer detail level, preventing rapid switching.", "返回更精细档位前额外跨越的距离，避免频繁切档，单位为格。");

	static String label(String path) {
		return PREFIX + path;
	}

	static String description(String path) {
		return label(path) + ".tooltip";
	}

	static String group(String name) {
		return PREFIX + "group." + name;
	}

	static Component navigation(String name) {
		var key = switch (name) {
			case "Appearance" -> NAVIGATION + "appearance";
			case "Behavior" -> NAVIGATION + "behavior";
			case "Keymap" -> NAVIGATION + "keymap";
			default -> name;
		};
		return Component.translatable(key);
	}
}
