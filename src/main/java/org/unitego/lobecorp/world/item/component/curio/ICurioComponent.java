package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.function.Consumer;

/// 饰品功能的执行入口；组件无穿戴者状态，临时效果由穿戴与卸下回调管理。
public interface ICurioComponent {
	default boolean canEquip(SlotContext context, ItemStack stack) {
		return true;
	}

	/// 吸收等损耗转化先于减伤和免伤，避免把恢复再次当作伤害处理。
	default float transformResourceDamage(LivingEntity wearer, LcDamageType type, float damage) {
		return damage;
	}

	default float resourceDamage(LivingEntity wearer, LcDamageType type, float damage, float current) {
		return damage;
	}

	default float healing(LivingEntity wearer, float amount) {
		return amount;
	}

	default boolean avoidsHealthDamage(LivingEntity wearer, float damage) {
		return false;
	}

	default void resourceChanged(LivingResourceChangeEvent event) {
	}

	default float weaponDamage(LivingEntity wearer, ItemStack weapon, float amount) {
		return amount;
	}

	/// 装备变更后的脏刷新，由统一装备联动入口调用。
	default void refreshEquipment(LivingEntity wearer) {
	}

	/// 仅用于确需逐 tick 执行的功能，不承担装备条件属性刷新。
	default void tick(LivingEntity wearer) {
	}

	default void tick(SlotContext context, ItemStack stack) {
		tick(context.entity());
	}

	default void unequip(LivingEntity wearer) {
	}

	default void unequip(SlotContext context, ItemStack stack) {
		unequip(context.entity());
	}

	default void appendTooltip(Consumer<Component> tooltip) {
	}
}
