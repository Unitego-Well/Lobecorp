package org.unitego.lobecorp.client.item.tooltip;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.ItemTooltipTranslationKeys;

/// 物品 tooltip 的详细展开键位；按住时读取原始键盘状态，兼容打开背包后 KeyMapping 不更新的情况。
@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public final class ItemTooltipKeyMappings {
	private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Lobecorp.id("item_tooltip"));
	private static final KeyMapping EXPAND = new KeyMapping(ItemTooltipTranslationKeys.KEY_EXPAND,
			GLFW.GLFW_KEY_LEFT_SHIFT, CATEGORY);

	private ItemTooltipKeyMappings() {
	}

	@SubscribeEvent
	public static void register(RegisterKeyMappingsEvent event) {
		event.registerCategory(CATEGORY);
		event.register(EXPAND);
	}

	public static boolean detailed() {
		var minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.getWindow() == null || EXPAND.isUnbound()) {
			return false;
		}
		var key = EXPAND.getKey();
		var window = minecraft.getWindow();
		return switch (key.getType()) {
			case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
			case MOUSE -> GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == GLFW.GLFW_PRESS;
			case SCANCODE -> false;
		};
	}

	public static Component hint() {
		return Component.translatable(ItemTooltipTranslationKeys.HOLD_FOR_DETAILS, EXPAND.getTranslatedKeyMessage());
	}
}
