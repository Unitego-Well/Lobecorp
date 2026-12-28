package org.unitego.lobecorp.registry.client.hud;

import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.unitego.lobecorp.client.hud.TopLeftHud;
import org.unitego.lobecorp.client.hud.boss.QueenBossBarHud;
import org.unitego.lobecorp.client.hud.encounter.EncounterHud;
import org.unitego.lobecorp.registry.client.encounter.hud.EncounterHudRegistration;

public interface PlayerHudRegistration {
	public static void register(RegisterGuiLayersEvent event) {
		WeaponHudRegistration.register(event);
		EncounterHudRegistration.register();
		event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, EncounterHud.ID, TopLeftHud.INSTANCE);
		event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, QueenBossBarHud.ID, QueenBossBarHud.INSTANCE);
	}
}
