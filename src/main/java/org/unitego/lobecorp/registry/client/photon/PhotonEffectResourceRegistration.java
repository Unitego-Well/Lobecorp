package org.unitego.lobecorp.registry.client.photon;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.runtime.PhotonOwnedEffectResources;
import org.unitego.lobecorp.client.photon.runtime.PhotonOwnedLaser;
import org.unitego.lobecorp.client.photon.runtime.QueenBeamResourcePreparation;

public interface PhotonEffectResourceRegistration {
	Identifier OWNED_EFFECT_RESOURCES = Lobecorp.id("photon_owned_effect_resources");
	Identifier FX_CACHE = Identifier.fromNamespaceAndPath("photon", "fx_cache");
	Identifier SHADER_RELOAD = Identifier.fromNamespaceAndPath("photon", "shader_reload");

	public static void registerReload(AddClientReloadListenersEvent event) {
		PhotonOwnedLaser.register();
		QueenBeamResourcePreparation.register();
		var owned = OWNED_EFFECT_RESOURCES;
		event.addListener(owned, new PhotonOwnedEffectResources());
		event.addDependency(FX_CACHE, owned);
		event.addDependency(SHADER_RELOAD, owned);
		event.addDependency(VanillaClientListeners.TEXTURES, owned);
		event.addDependency(VanillaClientListeners.ATLASES, owned);
		event.addDependency(VanillaClientListeners.SHADERS, owned);
	}
}
