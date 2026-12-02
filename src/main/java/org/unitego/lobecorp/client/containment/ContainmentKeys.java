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
	private static final KeyMapping WORK = new KeyMapping(ContainmentUiTranslationKeys.WORK_KEY,
			GLFW.GLFW_KEY_R, CATEGORY);

	public static void register(RegisterKeyMappingsEvent event) {
		event.registerCategory(CATEGORY);
		event.register(PROFILE);
		event.register(WORK);
	}

	public static boolean consumeProfile() {
		return PROFILE.consumeClick();
	}

	public static boolean consumeWork() {
		boolean clicked = WORK.consumeClick();
		while (WORK.consumeClick()) {
			clicked = true;
		}
		return clicked;
	}

	public static boolean workHeld() {
		return WORK.isDown();
	}

	public static Component workKeyText() {
		return WORK.getTranslatedKeyMessage();
	}

	public static Component profileKeyText() {
		return PROFILE.getTranslatedKeyMessage();
	}
}
