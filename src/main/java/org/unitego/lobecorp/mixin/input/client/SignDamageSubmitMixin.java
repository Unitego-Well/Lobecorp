package org.unitego.lobecorp.mixin.input.client;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;

@Mixin(AbstractSignEditScreen.class)
public class SignDamageSubmitMixin {
	@Inject(method = "removed", at = @At("HEAD"))
	private void lobecorp$submitted(CallbackInfo ci) {
		DamageActionReports.textSubmitted();
	}
}
