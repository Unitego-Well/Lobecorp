package org.unitego.lobecorp.registry.world.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.world.item.component.curio.CurioEquipmentCondition;

import java.util.Objects;

enum EquipmentLinks implements CurioEquipmentCondition {
	PINK, PINK_SUIT, COMPREHENSION_TETH, COMPREHENSION_HE, DA_CAPO_SUIT, SANGUINE_DESIRE,
	MAGIC_BULLET, NOISE_SUIT, GREEN_STEM;

	private volatile CurioEquipmentCondition condition = (wearer, weapon) -> false;

	void bind(CurioEquipmentCondition condition) {
		this.condition = Objects.requireNonNull(condition);
	}

	@Override
	public boolean matches(LivingEntity wearer, ItemStack weapon) {
		return condition.matches(wearer, weapon);
	}
}
