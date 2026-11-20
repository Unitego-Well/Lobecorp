package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;

public record AttackCadenceComponent(double baseSpeed, boolean ranged) implements IWeaponComponent {
	public AttackCadenceComponent {
		if (!Double.isFinite(baseSpeed) || baseSpeed <= 0) {
			throw new IllegalArgumentException("Attack speed must be positive");
		}
	}

	public int interval(LivingEntity owner, InteractionHand hand) {
		double ticks = 20.0 / HandAttackAttributeUtil.usableSpeed(owner, hand);
		return Math.max(1, (int) (ranged ? ticks : Math.ceil(ticks)));
	}

	public double animationRate(LivingEntity owner, InteractionHand hand) {
		return HandAttackAttributeUtil.usableSpeed(owner, hand) / Math.max(HandAttackAttributeUtil.MINIMUM_SPEED, baseSpeed);
	}
}
