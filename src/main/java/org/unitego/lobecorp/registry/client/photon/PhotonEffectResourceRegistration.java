package org.unitego.lobecorp.registry.client.photon;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.SpacetimeRiftPlayback;
import org.unitego.lobecorp.client.photon.runtime.PhotonOwnedEffectResources;
import org.unitego.lobecorp.client.photon.runtime.QueenBeamResourcePreparation;
import org.unitego.lobecorp.client.photon.runtime.QueenSkillEffects;

public interface PhotonEffectResourceRegistration {
	Identifier OWNED_EFFECT_RESOURCES = Lobecorp.id("photon_owned_effect_resources");
	Identifier RIFT_PLAYBACK = Lobecorp.id("rift_playback");
	Identifier FX_PRELOAD = Identifier.fromNamespaceAndPath("photon", "fx_preload");
	Identifier FX_CACHE = Identifier.fromNamespaceAndPath("photon", "fx_cache");
	Identifier SHADER_RELOAD = Identifier.fromNamespaceAndPath("photon", "shader_reload");

	public static void registerReload(AddClientReloadListenersEvent event) {
		SpacetimeRiftPlayback.registerPreload();
		event.addListener(RIFT_PLAYBACK, (ResourceManagerReloadListener) _ -> SpacetimeRiftPlayback.prepareFirstPlayback());
		event.addDependency(FX_PRELOAD, RIFT_PLAYBACK);
		QueenBeamResourcePreparation.register();
		QueenSkillEffects.registerPreload();
		var owned = OWNED_EFFECT_RESOURCES;
		event.addListener(owned, new PhotonOwnedEffectResources());
		event.addDependency(FX_CACHE, owned);
		event.addDependency(SHADER_RELOAD, owned);
		event.addDependency(VanillaClientListeners.TEXTURES, owned);
		event.addDependency(VanillaClientListeners.ATLASES, owned);
		event.addDependency(VanillaClientListeners.SHADERS, owned);
	}
}
