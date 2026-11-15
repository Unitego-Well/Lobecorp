package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public record RecoveryOnHitComponent(int minimum, int maximum) implements IWeaponHitComponent {
	@Override
	public void hit(LivingEntity owner, LivingEntity target, float actual) {
		float amount = owner.getRandom().nextInt(minimum, maximum + 1);
		owner.heal(amount);
		if (owner instanceof Player) {
			owner.lobecorp$healRationality(amount);
		}
	}
}
