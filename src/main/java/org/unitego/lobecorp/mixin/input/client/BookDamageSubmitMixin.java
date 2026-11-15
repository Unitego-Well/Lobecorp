package org.unitego.lobecorp.mixin.input.client;

import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;

@Mixin(BookEditScreen.class)
public class BookDamageSubmitMixin {
	@Inject(method = "saveChanges", at = @At("HEAD"))
	private void lobecorp$submitted(CallbackInfo ci) {
		DamageActionReports.textSubmitted();
	}
}
