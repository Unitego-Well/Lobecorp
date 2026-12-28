package org.unitego.lobecorp.events.client;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

import java.util.List;

/// 仅由 JEI 发现并加载，给打开的属性面板留出空间。
@JeiPlugin
public class AttributeJeiPlugin implements IModPlugin {
	@Override
	public Identifier getPluginUid() {
		return Lobecorp.id("attribute_panel");
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addGuiContainerHandler(PlayerAttributeScreen.class, new IGuiContainerHandler<PlayerAttributeScreen>() {
			@Override
			public List<Rect2i> getGuiExtraAreas(PlayerAttributeScreen screen) {
				return screen.detailAreas();
			}
		});
	}
}
