package org.unitego.lobecorp.registry.translation;

import static org.unitego.lobecorp.registry.translation.TranslationRegistry.register;

public interface CommandTranslationKeys {
	String PLAYER_MODEL_EXPORTED = register("commands.lobecorp.player_model.exported", "Composite model exported: %s", "混合模型已导出：%s");
	String PLAYER_MODEL_EXPORT_FAILED = register("commands.lobecorp.player_model.failed", "Composite model export failed: %s", "混合模型导出失败：%s");
	String COMMANDS_LOBECORP_ANIMATION_EMPTY_ITEM = register("commands.lobecorp.animation.empty_item", "Animation display item must not be empty.", "动画显示物品不能为空。");
}
