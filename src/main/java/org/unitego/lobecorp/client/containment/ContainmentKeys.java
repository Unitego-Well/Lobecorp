package org.unitego.lobecorp.client.containment;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;

public class ContainmentKeys {
	private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Lobecorp.id("containment"));
	private static final KeyMapping PROFILE = new KeyMapping(ContainmentUiTranslationKeys.PROFILE_KEY,
			GLFW.GLFW_KEY_P, CATEGORY);

	public static void register(RegisterKeyMappingsEvent event) {
		event.registerCategory(CATEGORY);
		event.register(PROFILE);
	}

	public static void tick() {
		var minecraft = net.minecraft.client.Minecraft.getInstance();
		while (PROFILE.consumeClick()) {
			if (minecraft.player != null && minecraft.screen == null) {
				minecraft.setScreen(SupervisorProfilePanel.create(minecraft.player));
			}
		}
	}

	public static Component workKeyText() {
		return Component.keybind("key.containment.containment.work");
	}

	public static Component profileKeyText() {
		return PROFILE.getTranslatedKeyMessage();
	}
}
