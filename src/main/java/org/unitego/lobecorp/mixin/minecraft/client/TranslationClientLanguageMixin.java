package org.unitego.lobecorp.mixin.minecraft.client;

import net.minecraft.client.resources.language.ClientLanguage;
import net.neoforged.fml.loading.FMLEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.development.TranslationLookupDiagnostics;

@Mixin(ClientLanguage.class)
public abstract class TranslationClientLanguageMixin {
	@Inject(method = "getOrDefault", at = @At("HEAD"))
	private void lobecorp$observeTranslation(String key, String defaultValue, CallbackInfoReturnable<String> callback) {
		if (!FMLEnvironment.isProduction()) {
			TranslationLookupDiagnostics.observe(key, ((ClientLanguage) (Object) this).has(key));
		}
	}
}
