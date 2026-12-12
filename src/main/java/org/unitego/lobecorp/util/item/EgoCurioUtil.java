package org.unitego.lobecorp.util.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.world.item.component.curio.ICurioComponent;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

public class EgoCurioUtil {
	public static List<ItemStack> equipped(LivingEntity entity) {
		return CuriosApi.getCuriosInventory(entity).map(inventory -> inventory.findCurios(stack -> stack.getItem() instanceof EgoCurioItem)
				.stream().map(result -> result.stack()).toList()).orElse(List.of());
	}

	public static float resourceDamage(LivingEntity entity, LcDamageType type, float damage) {
		if (damage <= 0) {
			return damage;
		}

		var active = components(entity);
		for (var component : active) {
			damage = component.transformResourceDamage(entity, type, damage);
			if (damage <= 0) {
				return damage;
			}
		}

		float current = type == LcDamageType.SPIRIT ? LcDamageUtil.getRationality(entity) : LcDamageUtil.getTheSoul(entity);
		for (var component : active) {
			damage = component.resourceDamage(entity, type, damage, current);
			if (damage <= 0) {
				return damage;
			}
		}

		return damage;
	}

	public static float healing(LivingEntity entity, float amount) {
		for (var component : components(entity)) {
			amount = component.healing(entity, amount);
		}

		return amount;
	}

	public static void resourceChanged(LivingResourceChangeEvent event) {
		components(event.getEntity()).forEach(component -> component.resourceChanged(event));
	}

	public static List<ICurioComponent> components(LivingEntity entity) {
		return equipped(entity).stream()
				.flatMap(stack -> ((EgoCurioItem) stack.getItem()).functionalComponents().stream())
				.toList();
	}

	public static boolean avoidsHealthDamage(LivingEntity entity, float damage) {
		return components(entity).stream()
				.anyMatch(component -> component.avoidsHealthDamage(entity, damage));
	}

	/// 供统一装备联动入口调用；不得与旧武器上的同一饰品伤害回调叠加。
	public static float weaponDamage(LivingEntity entity, ItemStack weapon, float amount) {
		for (var component : components(entity)) {
			amount = component.weaponDamage(entity, weapon, amount);
		}
		var mods = ModContributions.active();
		return mods == null ? amount : mods.equipmentDamage(entity, weapon, amount);
	}

	public static void refreshEquipment(LivingEntity entity) {
		if (!entity.level().isClientSide()) {
			components(entity).forEach(component -> component.refreshEquipment(entity));
		}
	}
}
