package org.unitego.lobecorp.world.item.curio;

import com.geckolib.animatable.GeoItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.unitego.egocurios.GiftItems;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentSynergyUtil;
import org.unitego.lobecorp.world.item.component.curio.ICurioComponent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;
import java.util.function.Consumer;

public class EgoCurioItem extends GiftItems.Gift {
	private final List<ICurioComponent> components;

	public EgoCurioItem(Properties properties, GiftItems.Definition definition, List<ICurioComponent> components) {
		super(properties, definition);
		this.components = List.copyOf(components);
	}

	public List<ICurioComponent> functionalComponents() {
		return components;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	                            Consumer<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, tooltip, flag);
		components.forEach(component -> component.appendTooltip(tooltip));
	}

	@Override
	public void onEquip(SlotContext context, ItemStack previous, ItemStack stack) {
		if (context.entity().level() instanceof ServerLevel level) {
			GeoItem.getOrAssignId(stack, level);
			EgoEquipmentSynergyUtil.markDirty(context.entity());
		}
	}

	@Override
	public void curioTick(SlotContext context, ItemStack stack) {
		if (!context.cosmetic() && !context.entity().level().isClientSide()) {
			// 套装槽启停和穿戴资格变化不会触发原版换装事件。只刷新联动，其他效果由组件驱动。
			EgoCurioUtil.refreshGift(context.entity(), stack, false);
			components.forEach(component -> component.tick(context, stack));
		}
	}

	@Override
	public void onUnequip(SlotContext context, ItemStack next, ItemStack stack) {
		if (!context.entity().level().isClientSide()) {
			if (!context.cosmetic()) {
				EgoCurioUtil.refreshGift(context.entity(), stack, true);
			}
			components.forEach(component -> component.unequip(context, stack));
		}
		EgoEquipmentSynergyUtil.markDirty(context.entity());
	}
}
