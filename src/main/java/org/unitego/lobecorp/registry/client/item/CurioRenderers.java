package org.unitego.lobecorp.registry.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.client.item.armor.EgoArmorRenderer;
import org.unitego.lobecorp.client.item.curio.ComprehensionBackCurioRenderer;
import org.unitego.lobecorp.client.item.curio.GeoCurioRenderer;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitSpec;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import top.theillusivec4.curios.api.client.ICurioRenderer;
import top.theillusivec4.curios.api.SlotContext;

import java.util.function.Function;

public interface CurioRenderers {
	public static void registerArmorSuit(EgoArmorSuitItem item, Function<EgoArmorSuitSpec.Appearance, ICurioRenderer> factory) {
		var appearance = item.spec().appearance();
		if (appearance != null) {
			ICurioRenderer.register(item, () -> {
				var renderer = factory.apply(appearance);
				return renderer == null || renderer == ICurioRenderer.DEFAULT
						? ICurioRenderer.DEFAULT : new ArmorSuitRenderer(renderer);
			});
		}
	}

	public static boolean canDrawArmorSuit(SlotContext context, ItemStack stack) {
		if (!context.visible() || !EgoArmorSuitUtil.isPrimary(context) || !(stack.getItem() instanceof EgoArmorSuitItem item)
				|| ICurioRenderer.get(stack) == ICurioRenderer.DEFAULT) {
			return false;
		}

		var appearance = item.spec().appearance();
		var resources = Minecraft.getInstance().getResourceManager();
		return appearance != null && resources.getResource(appearance.model()).isPresent()
				&& resources.getResource(appearance.texture()).isPresent();
	}

	class ArmorSuitRenderer implements ICurioRenderer {
		private final ICurioRenderer delegate;

		private ArmorSuitRenderer(ICurioRenderer delegate) {
			this.delegate = delegate;
		}

		@Override
		public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
				ItemStack stack, SlotContext slot, PoseStack poses, SubmitNodeCollector collector, int light,
				S state, RenderLayerParent<S, M> parent, EntityRendererProvider.Context context, float yaw, float pitch) {
			if (canDrawArmorSuit(slot, stack)) {
				delegate.render(stack, slot, poses, collector, light, state, parent, context, yaw, pitch);
			}
		}
	}

	public static void register() {
		for (var entry : EgoArmorItems.SUITS.getEntries()) {
			if (entry.get() instanceof EgoArmorSuitItem item && item.spec().synergySuit() instanceof EgoArmorItems.Suit suit) {
				registerArmorSuit(item, appearance -> new EgoArmorRenderer(suit.chestplate().get().suit()));
			}
		}

		var comprehension = EgoCuriosItems.COMPREHENSION_BACK.get();
		ICurioRenderer.register(comprehension,
				() -> new ComprehensionBackCurioRenderer(EgoCuriosItems.COMPREHENSION_BACK.getId().getPath()));
		for (var entry : EgoCuriosItems.REGISTER.getEntries()) {
			var item = entry.get();
			var name = entry.getId().getPath();
			if (item != comprehension && item instanceof EgoCurioItem) {
				ICurioRenderer.register(item, () -> new GeoCurioRenderer(name));
			}
		}
	}
}
