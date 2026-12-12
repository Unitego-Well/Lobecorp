package org.unitego.lobecorp.mixin.minecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface ItemRenderLayerAccessor {
	@Accessor("specialRenderer")
	@Nullable SpecialModelRenderer<?> lobecorp$getSpecialRenderer();

	@Accessor("argumentForSpecialRendering")
	@Nullable Object lobecorp$getSpecialArgument();

	@Invoker("applyTransform")
	void lobecorp$applyTransform(PoseStack.Pose pose);
}
