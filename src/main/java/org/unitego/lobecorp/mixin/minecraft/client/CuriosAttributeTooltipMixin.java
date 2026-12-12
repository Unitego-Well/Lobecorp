package org.unitego.lobecorp.mixin.minecraft.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.client.item.tooltip.ItemAttributeTooltip;
import top.theillusivec4.curios.client.CuriosClientEvents;

@Mixin(value = CuriosClientEvents.class, remap = false)
public class CuriosAttributeTooltipMixin {
	@WrapOperation(method = "onAttributeTooltip", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/neoforged/neoforge/common/util/AttributeTooltipContext;of(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Lnet/minecraft/world/item/TooltipFlag;)Lnet/neoforged/neoforge/common/util/AttributeTooltipContext;"), remap = false)
	private AttributeTooltipContext lobecorp$carryAttributeCapture(@Nullable Player player, TooltipContext itemCtx,
	                                                               TooltipDisplay tooltipDisplay, TooltipFlag flag,
	                                                               Operation<AttributeTooltipContext> original) {
		var wrapped = original.call(player, itemCtx, tooltipDisplay, flag);
		return itemCtx instanceof ItemAttributeTooltip.Context capture ? capture.withSource(wrapped) : wrapped;
	}
}
