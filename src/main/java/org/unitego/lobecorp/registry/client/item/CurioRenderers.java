package org.unitego.lobecorp.registry.client.item;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.client.item.curio.ComprehensionBackCurioRenderer;
import org.unitego.lobecorp.client.item.curio.GeoCurioRenderer;
import org.unitego.egocurios.GiftRenderers;
import org.unitego.lobecorp.world.item.curio.ComprehensionBackCurioItem;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import top.theillusivec4.curios.api.client.ICurioRenderer;
import top.theillusivec4.curios.api.SlotContext;


public interface CurioRenderers {
	public static boolean canDrawArmorSuit(SlotContext context, ItemStack stack) {
		if (!context.visible() || !EgoArmorSuitUtil.isPrimary(context) || EgoArmorItems.suit(stack) == null
				|| ICurioRenderer.get(stack) == ICurioRenderer.DEFAULT) {
			return false;
		}

		var appearance = EgoArmorItems.suit(stack).spec().appearance();
		var resources = Minecraft.getInstance().getResourceManager();
		return appearance != null && resources.getResource(appearance.model()).isPresent()
				&& resources.getResource(appearance.texture()).isPresent();
	}

	static void bindGiftRenderers() {
		GiftRenderers.register(ComprehensionBackCurioItem.class, ComprehensionBackCurioRenderer::new);
		GiftRenderers.register(EgoCurioItem.class, GeoCurioRenderer::new);
	}
}
