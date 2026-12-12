package org.unitego.lobecorp.util.entity.combat;

import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;

public class HandAttackAttributeUtil {

	public static final double MINIMUM_SPEED = .05;

	public static Holder<Attribute> damageAttribute(InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? LcAttributes.ATTACK_DAMAGE_MAIN_HAND : LcAttributes.ATTACK_DAMAGE_OFF_HAND;
	}

	public static Holder<Attribute> speedAttribute(InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? LcAttributes.ATTACK_SPEED_MAIN_HAND : LcAttributes.ATTACK_SPEED_OFF_HAND;
	}

	public static float damage(LivingEntity owner, InteractionHand hand) {
		return (float) (value(owner, Attributes.ATTACK_DAMAGE) + damageBonus(owner, hand));
	}

	public static double damageBonus(LivingEntity owner, InteractionHand hand) {
		return value(owner, damageAttribute(hand));
	}

	public static double speed(LivingEntity owner, InteractionHand hand) {
		return value(owner, Attributes.ATTACK_SPEED) + speedBonus(owner, hand);
	}

	public static double speedBonus(LivingEntity owner, InteractionHand hand) {
		return value(owner, speedAttribute(hand));
	}

	public static double usableSpeed(LivingEntity owner, InteractionHand hand) {
		return Math.max(MINIMUM_SPEED, speed(owner, hand));
	}

	private static double value(LivingEntity owner, Holder<Attribute> attribute) {
		return owner.getAttributes().hasAttribute(attribute) ? owner.getAttributeValue(attribute) : attribute.value().getDefaultValue();
	}
}
