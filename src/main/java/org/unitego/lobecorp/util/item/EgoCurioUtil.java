package org.unitego.lobecorp.util.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import org.unitego.egocurios.GiftEffects;
import org.unitego.seedoflight.api.combat.ResourceDamageEvent;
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
		if (damage <= 0 || !Float.isFinite(damage)) return damage;

		boolean spirit = type == LcDamageType.SPIRIT;
		var resource = spirit ? ResourceDamageEvent.Resource.SPIRIT : ResourceDamageEvent.Resource.SOUL;
		float current = spirit ? LcDamageUtil.getRationality(entity) : LcDamageUtil.getTheSoul(entity);
		return NeoForge.EVENT_BUS.post(new ResourceDamageEvent(entity, resource, current, damage)).damage();
	}

	public static void resourceChanged(LivingResourceChangeEvent event) {
		if (event.getSource() != null && event.getDamageType() == LcDamageType.SPIRIT) {
			GiftEffects.refundSpirit(event.getEntity(), event.getOldValue() - event.getNewValue());
		}
	}

	public static List<ICurioComponent> components(LivingEntity entity) {
		return equipped(entity).stream()
				.flatMap(stack -> ((EgoCurioItem) stack.getItem()).functionalComponents().stream())
				.toList();
	}

	/// 供统一装备联动入口调用；不得与旧武器上的同一饰品伤害回调叠加。
	public static float weaponDamage(LivingEntity entity, ItemStack weapon, float amount) {
		return ModContributions.active().equipmentDamage(entity, weapon, amount);
	}

	public static void refreshEquipment(LivingEntity entity) {
		if (!entity.level().isClientSide()) {
			for (var stack : equipped(entity)) {
				refreshGift(entity, stack, false);
				((EgoCurioItem) stack.getItem()).functionalComponents().forEach(component -> component.refreshEquipment(entity));
			}
		}
	}

	public static void refreshGift(LivingEntity wearer, ItemStack stack, boolean removed) {
		if (GiftEffects.refreshEquipment(wearer, stack, removed)) {
			LcDamageUtil.refreshResources(wearer);
		}
	}
}
