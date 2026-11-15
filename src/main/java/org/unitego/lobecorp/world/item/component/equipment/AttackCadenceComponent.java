package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;

public record AttackCadenceComponent(double baseSpeed, boolean ranged) implements IWeaponComponent {
	public AttackCadenceComponent {
		if (!Double.isFinite(baseSpeed) || baseSpeed <= 0) {
			throw new IllegalArgumentException("Attack speed must be positive");
		}
	}

	public int interval(LivingEntity owner, InteractionHand hand) {
		double speed = owner.getAttributeValue(Attributes.ATTACK_SPEED);
		if (ranged) {
			var attribute = hand == InteractionHand.MAIN_HAND
					? LcAttributes.ATTACK_SPEED_MAIN_HAND : LcAttributes.ATTACK_SPEED_OFF_HAND;
			if (owner.getAttribute(attribute) != null) {
				speed += owner.getAttributeValue(attribute);
			}
		}
		double ticks = 20.0 / Math.max(.05, speed);
		return Math.max(1, (int) (ranged ? ticks : Math.ceil(ticks)));
	}
}
