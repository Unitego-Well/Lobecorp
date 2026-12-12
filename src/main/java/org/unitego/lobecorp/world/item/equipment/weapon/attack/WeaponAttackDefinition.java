package org.unitego.lobecorp.world.item.equipment.weapon.attack;

import net.minecraft.world.InteractionHand;

public abstract class WeaponAttackDefinition {
	private final double range;
	private final HandPolicy hands;

	protected WeaponAttackDefinition(double range) {
		this(range, HandPolicy.MAIN_HAND);
	}

	protected WeaponAttackDefinition(double range, HandPolicy hands) {
		if (!Double.isFinite(range) || range <= 0) {
			throw new IllegalArgumentException("Attack range must be positive");
		}
		this.range = range;
		this.hands = hands;
	}

	public double range() {
		return range;
	}

	public final boolean allows(InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND || hands == HandPolicy.BOTH;
	}

	public abstract boolean remote();

	public enum HandPolicy {
		MAIN_HAND, BOTH
	}

}
