package org.unitego.lobecorp.mixin.minecraft.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
	@Accessor("activeLayerCount")
	int lobecorp$getActiveLayerCount();

	@Accessor("layers")
	ItemStackRenderState.LayerRenderState[] lobecorp$getLayers();
}
