package org.unitego.lobecorp.world.item.equipment.armor;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.google.common.collect.ImmutableMultimap;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems.Suit;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentSynergyUtil;
import org.unitego.egoequipment.api.SuitSlot;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.CuriosDataComponents;
import top.theillusivec4.curios.api.SlotAttribute;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public class EgoArmorSuitItem extends Item implements ICurioItem, GeoItem, SuitSlot.Suit {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final EgoArmorSuitSpec spec;

	public EgoArmorSuitItem(Properties properties, EgoArmorSuitSpec spec) {
		super(DangerLevelUtil.withLevel(properties.stacksTo(1).fireResistant(), spec.dangerLevel()));
		this.spec = spec;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

	public EgoArmorSuitSpec spec() {
		return spec;
	}

	@Override
	public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
		return spec.synergySuit() instanceof Suit suit
				? suit.nativeModifiers(spec.dangerLevel()) : ICurioItem.super.getDefaultCurioAttributeModifiers(stack);
	}

	@Override
	public boolean isActive(LivingEntity wearer, ItemStack stack) {
		return stack.getOrDefault(LcDataComponents.VIRTUE_REQUIREMENTS.get(), VirtueRequirements.NONE).canUse(wearer);
	}

	@Override
	public boolean canEquip(SlotContext context, ItemStack stack) {
		return EgoArmorSuitUtil.isPrimary(context)
				&& (EgoArmorSuitUtil.isCurrentPrimary(context, stack) || isActive(context.entity(), stack));
	}

	@Override
	public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
		return EgoArmorSuitUtil.isPrimary(context) && isActive(context.entity(), stack);
	}

	@Override
	public void onEquip(SlotContext context, ItemStack previous, ItemStack stack) {
		var wearer = context.entity();
		if (!wearer.level().isClientSide() && EgoArmorSuitUtil.isCurrentPrimary(context, stack)) {
			boolean active = isActive(wearer, stack);
			updateNativeModifiers(wearer, active ? nativeModifiers(context, stack) : ImmutableMultimap.of());
			wearer.getData(LcAttachmentTypes.EGO_SYNERGY).updateArmorSuit(active);
			EgoEquipmentSynergyUtil.markDirty(wearer);
		}
	}

	@Override
	public void curioTick(SlotContext context, ItemStack stack) {
		if (!context.entity().level().isClientSide() && EgoArmorSuitUtil.isCurrentPrimary(context, stack)) {
			var wearer = context.entity();
			boolean active = isActive(wearer, stack);
			updateNativeModifiers(wearer, active ? nativeModifiers(context, stack) : ImmutableMultimap.of());
			wearer.getData(LcAttachmentTypes.EGO_SYNERGY).updateArmorSuit(active);
			spec.effect().update(wearer, stack, active);
		}
	}

	@Override
	public void onUnequip(SlotContext context, ItemStack next, ItemStack stack) {
		if (!context.entity().level().isClientSide() && EgoArmorSuitUtil.isPrimary(context)) {
			spec.effect().update(context.entity(), stack, false);
			updateNativeModifiers(context.entity(), ImmutableMultimap.of());
			context.entity().getData(LcAttachmentTypes.EGO_SYNERGY).updateArmorSuit(false);
			EgoEquipmentSynergyUtil.markDirty(context.entity());
		}
	}

	public static void deferNativeModifiers(CurioAttributeModifierEvent event) {
		if (event.getItemStack().getItem() instanceof EgoArmorSuitItem) {
			event.clearModifiers();
		}
	}

	private ImmutableMultimap<Holder<Attribute>, AttributeModifier> nativeModifiers(SlotContext context, ItemStack stack) {
		var builder = ImmutableMultimap.<Holder<Attribute>, AttributeModifier>builder();
		resolveNativeModifiers(stack).forEach(context, builder::put);
		return builder.build();
	}

	public CurioAttributeModifiers resolveNativeModifiers(ItemStack stack) {
		var modifiers = CuriosDataComponents.getCurioAttributeModifiersOrEmpty(stack);
		return modifiers.modifiers().isEmpty() ? getDefaultCurioAttributeModifiers(stack) : modifiers;
	}

	private static void updateNativeModifiers(LivingEntity wearer, ImmutableMultimap<Holder<Attribute>, AttributeModifier> next) {
		var state = wearer.getData(LcAttachmentTypes.EGO_SYNERGY);
		var previous = state.armorSuitModifiers();
		if (previous.equals(next)) {
			return;
		}

		var inventory = CuriosApi.getCuriosInventory(wearer);
		previous.forEach((attribute, modifier) -> {
			if (attribute.value() instanceof SlotAttribute slot) {
				inventory.ifPresent(handler -> handler.removeSlotModifier(slot.id(), modifier.id()));
			} else {
				var instance = wearer.getAttribute(attribute);
				if (instance != null) {
					instance.removeModifier(modifier.id());
				}
			}
		});
		next.forEach((attribute, modifier) -> {
			if (attribute.value() instanceof SlotAttribute slot) {
				inventory.ifPresent(handler -> handler.addTransientSlotModifier(slot.id(), modifier.id(),
						modifier.amount(), modifier.operation()));
			} else {
				var instance = wearer.getAttribute(attribute);
				if (instance != null) {
					instance.addOrUpdateTransientModifier(modifier);
				}
			}
		});
		state.setArmorSuitModifiers(next);
	}
}
