package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface VisualTranslationKeys {
	String VISUAL_QUALITY_SETTINGS = register("settings.lobecorp.visual_quality", "Visual quality", "动态视觉精细度");
	String SYNC_ANIMATION_RESOURCES = register("settings.lobecorp.sync_animation_resources", "Synchronize models and animations", "强制同步模型与动画");
	String SYNC_ANIMATION_FAILED = register("settings.lobecorp.sync_animation_failed", "Model and animation synchronization failed", "模型与动画同步失败");
}
