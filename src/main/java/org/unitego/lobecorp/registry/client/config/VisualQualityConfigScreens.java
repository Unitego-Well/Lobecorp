package org.unitego.lobecorp.registry.client.config;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.config.VisualQualityConfigScreen;

public interface VisualQualityConfigScreens {
	static void register() {
		ModList.get().getModContainerById(Lobecorp.NAMESPACE).orElseThrow()
				.registerExtensionPoint(IConfigScreenFactory.class, VisualQualityConfigScreen::new);
	}
}
