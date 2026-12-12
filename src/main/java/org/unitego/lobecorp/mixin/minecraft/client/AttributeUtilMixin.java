package org.unitego.lobecorp.mixin.minecraft.client;

import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.neoforged.neoforge.common.util.AttributeUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.client.item.tooltip.ItemAttributeTooltip;
import org.unitego.lobecorp.config.client.ClientConfig;

import java.util.function.Consumer;

@Mixin(AttributeUtil.class)
public class AttributeUtilMixin {
	@WrapMethod(method = "addAttributeTooltips", remap = false)
	private static void lobecorp$mergeAttributeSlots(ItemStack stack, Consumer<Component> tooltip,
	                                                 TooltipDisplay tooltipDisplay, AttributeTooltipContext ctx,
	                                                 Operation<Void> original) {
		if (!ClientConfig.specification().isLoaded() || !ClientConfig.MERGE_ATTRIBUTE_TOOLTIPS.get()) {
			original.call(stack, tooltip, tooltipDisplay, ctx);
			return;
		}

		var collected = new ItemAttributeTooltip();
		original.call(stack, collected, tooltipDisplay, collected.context(ctx));
		collected.appendTo(tooltip);
	}

	@WrapMethod(method = "applyTextFor", remap = false)
	private static void lobecorp$displayAttackBaseValues(ItemStack stack, Consumer<Component> tooltip,
	                                                     Multimap<Holder<Attribute>, AttributeModifier> modifierMap,
	                                                     AttributeTooltipContext ctx, Operation<Void> original) {
		var display = ItemAttributeTooltip.displayModifiers(modifierMap);
		var context = ctx instanceof ItemAttributeTooltip.Context capture ? capture.forModifiers(display) : ctx;
		original.call(stack, tooltip, display, context);
	}

	@SuppressWarnings("LocalMayUseName")
	@WrapOperation(method = {"applyTextFor", "lambda$applyTextFor$1"}, at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;toComponent(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;Lnet/minecraft/world/item/TooltipFlag;)Lnet/minecraft/network/chat/MutableComponent;"), remap = false)
	private static MutableComponent lobecorp$rememberModifier(Attribute attribute, AttributeModifier modifier,
	                                                          TooltipFlag flag, Operation<MutableComponent> original,
	                                                          @Local(argsOnly = true) AttributeTooltipContext context) {
		var line = original.call(attribute, modifier, flag);
		if (context instanceof ItemAttributeTooltip.Context capture) {
			capture.trackModifier(line, attribute, modifier);
		}
		return line;
	}

	@SuppressWarnings("LocalMayUseName")
	@WrapOperation(method = "applyTextFor", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;toBaseComponent(DDZLnet/minecraft/world/item/TooltipFlag;)Lnet/minecraft/network/chat/MutableComponent;"), remap = false)
	private static MutableComponent lobecorp$rememberBaseValue(Attribute attribute, double value, double entityBase,
	                                                           boolean merged, TooltipFlag flag, Operation<MutableComponent> original,
	                                                           @Local(argsOnly = true) AttributeTooltipContext context) {
		var line = original.call(attribute, value, entityBase, merged, flag);
		if (context instanceof ItemAttributeTooltip.Context capture) {
			capture.trackBase(line, attribute, value, entityBase, merged);
		}
		return line;
	}
}
