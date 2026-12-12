package org.unitego.lobecorp.mixin.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.development.TranslationLookupDiagnostics;

@Mixin(LanguageManager.class)
public abstract class TranslationLanguageManagerMixin {
	@Shadow
	private String currentCode;

	@Inject(method = "onResourceManagerReload", at = @At("HEAD"))
	private void lobecorp$updateCurrentLanguage(ResourceManager resourceManager, CallbackInfo callback) {
		TranslationLookupDiagnostics.start(Minecraft.getInstance().gameDirectory.toPath());
		TranslationLookupDiagnostics.setLanguage(currentCode);
	}
}
