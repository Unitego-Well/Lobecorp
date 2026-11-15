package org.unitego.lobecorp.world.item.curio;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentSynergyUtil;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.world.item.component.curio.ICurioComponent;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;
import java.util.function.Consumer;

/// 饰品属性由Curios临时应用与卸下；保留老项目各子属性独立取值。
public class EgoCurioItem extends Item implements ICurioItem, GeoItem {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final String slot;
	private final CurioAttributeModifiers modifiers;
	private final boolean enderMask;
	private final List<ICurioComponent> components;

	public EgoCurioItem(Properties properties, String slot, CurioAttributeModifiers modifiers, boolean enderMask,
	                    List<ICurioComponent> components) {
		super(properties
				.stacksTo(1)
				.fireResistant());
		this.slot = slot;
		this.enderMask = enderMask;
		this.modifiers = modifiers;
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
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	public String slot() {
		return slot;
	}

	@Override
	public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
		return modifiers;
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
		if (!context.entity().level().isClientSide()) {
			components.forEach(component -> component.tick(context.entity()));
		}
	}

	@Override
	public void onUnequip(SlotContext context, ItemStack next, ItemStack stack) {
		if (!context.entity().level().isClientSide()) {
			components.forEach(component -> component.unequip(context.entity()));
		}
		EgoEquipmentSynergyUtil.markDirty(context.entity());
	}

	@Override
	public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
		return true;
	}

	@Override
	public boolean canEquip(SlotContext context, ItemStack stack) {
		if (!context.identifier().equals(EgoCurioSlots.identifier(slot))
				&& !(slot.equals(EgoCurioSlots.BACK)
				&& (context.identifier().equals(EgoCurioSlots.identifier(EgoCurioSlots.LEFT_BACK))
				|| context.identifier().equals(EgoCurioSlots.identifier(EgoCurioSlots.RIGHT_BACK))))) {
			return false;
		}

		return components.stream().allMatch(component -> component.canEquip(context, stack));
	}

	@Override
	public boolean isEnderMask(SlotContext context, EnderMan enderman, ItemStack stack) {
		return enderMask;
	}

}
