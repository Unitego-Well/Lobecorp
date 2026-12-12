package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class WeaponDamageBonusComponent implements ICurioComponent {
	private final CurioEquipmentCondition condition;
	private final float addition;
	private final float multiplier;
	private final boolean mainHandOnly;

	public WeaponDamageBonusComponent(CurioEquipmentCondition condition, float addition, float multiplier) {
		this(condition, addition, multiplier, false);
	}

	public WeaponDamageBonusComponent(CurioEquipmentCondition condition, float addition, float multiplier,
	                                 boolean mainHandOnly) {
		this.condition = condition;
		this.addition = addition;
		this.multiplier = multiplier;
		this.mainHandOnly = mainHandOnly;
	}

	@Override
	public float weaponDamage(LivingEntity wearer, ItemStack weapon, float amount) {
		return (!mainHandOnly || isMainHandWeapon(wearer, weapon)) && condition.matches(wearer, weapon)
				? (amount + addition) * multiplier : amount;
	}

	private static boolean isMainHandWeapon(LivingEntity wearer, ItemStack weapon) {
		var mainHand = wearer.getMainHandItem();
		return weapon == mainHand || weapon != wearer.getOffhandItem()
				&& ItemStack.isSameItemSameComponents(weapon, mainHand);
	}
}
