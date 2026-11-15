package org.unitego.lobecorp.util.item.equipment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.HashSet;

public class EgoEquipmentSynergyUtil {
	public static void markDirty(LivingEntity owner) {
		if (!owner.level().isClientSide()) {
			owner.getData(LcAttachmentTypes.EGO_SYNERGY).markDirty();
		}
	}

	public static void tick(LivingEntity owner) {
		var state = owner.getExistingDataOrNull(LcAttachmentTypes.EGO_SYNERGY);
		if (state == null || !state.dirty() || owner.level().isClientSide()) {
			return;
		}
		EgoCurioUtil.refreshEquipment(owner);
		var gifts = new HashSet<String>();
		EgoCurioUtil.equipped(owner).forEach(stack -> gifts.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()));
		state.refreshed(gifts);
	}

	public static float damage(LivingEntity owner, IEgoWeapon weapon, float amount) {
		tick(owner);
		return EgoCurioUtil.weaponDamage(owner, weapon.heldStack(owner), amount);
	}
}
