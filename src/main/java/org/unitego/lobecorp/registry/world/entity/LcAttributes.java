package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.seedoflight.api.combat.CombatAttributes;

public interface LcAttributes {
	DeferredHolder<Attribute, RangedAttribute> ATTACK_DAMAGE_MAIN_HAND = CombatAttributes.ATTACK_DAMAGE_MAIN_HAND;
	DeferredHolder<Attribute, RangedAttribute> ATTACK_DAMAGE_OFF_HAND = CombatAttributes.ATTACK_DAMAGE_OFF_HAND;
	DeferredHolder<Attribute, RangedAttribute> ATTACK_SPEED_MAIN_HAND = CombatAttributes.ATTACK_SPEED_MAIN_HAND;
	DeferredHolder<Attribute, RangedAttribute> ATTACK_SPEED_OFF_HAND = CombatAttributes.ATTACK_SPEED_OFF_HAND;
	DeferredHolder<Attribute, RangedAttribute> PHYSICS_VULNERABLE = CombatAttributes.PHYSICAL;
	DeferredHolder<Attribute, RangedAttribute> SPIRIT_VULNERABLE = CombatAttributes.SPIRIT;
	DeferredHolder<Attribute, RangedAttribute> EROSION_VULNERABLE = CombatAttributes.EROSION;
	DeferredHolder<Attribute, RangedAttribute> THE_SOUL_VULNERABLE = CombatAttributes.SOUL;
	DeferredHolder<Attribute, RangedAttribute> PHYSICS_DEFENSE = CombatAttributes.PHYSICAL_DEFENSE;
	DeferredHolder<Attribute, RangedAttribute> SPIRIT_DEFENSE = CombatAttributes.SPIRIT_DEFENSE;
	DeferredHolder<Attribute, RangedAttribute> EROSION_DEFENSE = CombatAttributes.EROSION_DEFENSE;
	DeferredHolder<Attribute, RangedAttribute> THE_SOUL_DEFENSE = CombatAttributes.SOUL_DEFENSE;
	DeferredHolder<Attribute, RangedAttribute> MAX_RATIONALITY = CombatAttributes.MAX_RATIONALITY;
	DeferredHolder<Attribute, RangedAttribute> MAX_THE_SOUL = CombatAttributes.MAX_SOUL;
	DeferredHolder<Attribute, RangedAttribute> ENTITY_SKILL_COOLDOWN_MULTIPLIER = CombatAttributes.SKILL_COOLDOWN_MULTIPLIER;
	DeferredHolder<Attribute, RangedAttribute> ENTITY_SKILL_COOLDOWN_SPEED = CombatAttributes.SKILL_COOLDOWN_SPEED;
	DeferredHolder<Attribute, RangedAttribute> DAMAGE_TAKEN_MULTIPLIER = CombatAttributes.DAMAGE_TAKEN;
	DeferredHolder<Attribute, RangedAttribute> RATIONALITY_RECOVERY_AMOUNT = CombatAttributes.RATIONALITY_RECOVERY_AMOUNT;
	DeferredHolder<Attribute, RangedAttribute> RATIONALITY_RECOVERY_INTERVAL = CombatAttributes.RATIONALITY_RECOVERY_INTERVAL;
	DeferredHolder<Attribute, RangedAttribute> RATIONALITY_RECOVERY_DELAY = CombatAttributes.RATIONALITY_RECOVERY_DELAY;
	DeferredHolder<Attribute, RangedAttribute> SOUL_RECOVERY_AMOUNT = CombatAttributes.SOUL_RECOVERY_AMOUNT;
	DeferredHolder<Attribute, RangedAttribute> SOUL_RECOVERY_INTERVAL = CombatAttributes.SOUL_RECOVERY_INTERVAL;
	DeferredHolder<Attribute, RangedAttribute> SOUL_RECOVERY_DELAY = CombatAttributes.SOUL_RECOVERY_DELAY;
	DeferredHolder<Attribute, RangedAttribute> FORTITUDE_POINTS = CombatAttributes.FORTITUDE;
	DeferredHolder<Attribute, RangedAttribute> PRUDENCE_POINTS = CombatAttributes.PRUDENCE;
	DeferredHolder<Attribute, RangedAttribute> TEMPERANCE_POINTS = CombatAttributes.TEMPERANCE;
	DeferredHolder<Attribute, RangedAttribute> JUSTICE_POINTS = CombatAttributes.JUSTICE;
	DeferredHolder<Attribute, RangedAttribute> WORK_SUCCESS_RATE = CombatAttributes.WORK_SUCCESS;
	DeferredHolder<Attribute, RangedAttribute> WORK_SPEED = CombatAttributes.WORK_SPEED;
}
