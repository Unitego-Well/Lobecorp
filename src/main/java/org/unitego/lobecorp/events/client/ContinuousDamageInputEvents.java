package org.unitego.lobecorp.events.client;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;
import org.unitego.lobecorp.registry.world.damage.DamageActions;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class ContinuousDamageInputEvents {
	@SubscribeEvent
	public static void opening(ScreenEvent.Opening event) {
		if (!event.isCanceled() && event.getNewScreen() != null) {
			DamageActionReports.report(DamageActions.GUI_OPEN, "", 1);
			if (event.getNewScreen() instanceof InventoryScreen) {
				DamageActionReports.report(DamageActions.CONTAINER_OPEN, "", 1);
			}
		}
	}

	@SubscribeEvent
	public static void closing(ScreenEvent.Closing event) {
		DamageActionReports.report(DamageActions.GUI_CLOSE, "", 1);
		if (event.getScreen() instanceof InventoryScreen) {
			DamageActionReports.report(DamageActions.CONTAINER_CLOSE, "", 1);
		}
	}

	@SubscribeEvent
	public static void key(InputEvent.Key event) {
		if (event.getAction() != GLFW.GLFW_RELEASE) {
			DamageActionReports.report(DamageActions.KEY_PRESS, Integer.toString(event.getKey()), 1);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void chatSubmitted(ClientChatEvent event) {
		if (!event.isCanceled()) {
			DamageActionReports.textSubmitted();
		}
	}
}
