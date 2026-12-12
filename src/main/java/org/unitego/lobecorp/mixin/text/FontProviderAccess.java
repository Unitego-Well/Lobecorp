package org.unitego.lobecorp.mixin.text;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Font.class)
public interface FontProviderAccess {
	@Accessor("provider") Font.Provider lobecorp$provider();
}
