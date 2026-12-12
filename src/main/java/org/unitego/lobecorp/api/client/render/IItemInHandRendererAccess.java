package org.unitego.lobecorp.api.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.NoMixinException;

public interface IItemInHandRendererAccess {
	default void lobecorp$renderMap(PoseStack poseStack, SubmitNodeCollector collector, int light, ItemStack stack) {
		throw new NoMixinException();
	}
}
