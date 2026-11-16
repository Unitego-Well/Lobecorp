package org.unitego.lobecorp.world.item.equipment.armor;

import net.minecraft.world.entity.LivingEntity;

public interface IArmorSuit {
	boolean matches(LivingEntity entity);
}
