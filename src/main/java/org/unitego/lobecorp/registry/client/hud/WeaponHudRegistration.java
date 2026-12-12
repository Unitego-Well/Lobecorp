package org.unitego.lobecorp.registry.client.hud;

import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.unitego.lobecorp.client.hud.weapon.WeaponChargeHud;
import org.unitego.lobecorp.client.hud.weapon.WeaponSkillHintsHud;

public interface WeaponHudRegistration {
	static void register(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.HOTBAR, WeaponSkillHintsHud.ID, WeaponSkillHintsHud.INSTANCE);
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, WeaponChargeHud.CROSSHAIR_ID, WeaponChargeHud.CROSSHAIR);
		event.registerAbove(VanillaGuiLayers.HOTBAR, WeaponChargeHud.HOTBAR_ID, WeaponChargeHud.HOTBAR);
	}
}
