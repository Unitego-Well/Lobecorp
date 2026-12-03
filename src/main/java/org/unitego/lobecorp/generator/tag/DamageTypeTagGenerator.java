package org.unitego.lobecorp.generator.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.DamageTypeTagsProvider;
import net.minecraft.tags.DamageTypeTags;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.tag.ContinuousDamageTags;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;

import java.util.concurrent.CompletableFuture;
import java.util.List;

public class DamageTypeTagGenerator extends DamageTypeTagsProvider {
	public DamageTypeTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(output, lookupProvider, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		var continuous = tag(ContinuousDamageTags.CONTINUOUS).add(LcDamageTypes.CONTINUOUS_DAMAGE);
		LcDamageTypes.CONTINUOUS.keys().forEach(continuous::add);
		var managed = tag(EgoEquipmentTags.MANAGED_ATTACK).add(LcDamageTypes.PLAYER_SKILL_PHYSICS, LcDamageTypes.PLAYER_SKILL_EROSION);
		LcDamageTypes.WEAPON_STAR.keys().forEach(managed::add);
		LcDamageTypes.THROWN_STAR.keys().forEach(managed::add);
		tag(EgoEquipmentTags.NATIVE_ATTACK);
		for (var color : LcDamageType.values()) {
			var types = tag(color.getTag());
			for (var family : List.of(LcDamageTypes.SKILL, LcDamageTypes.WEAPON_STAR, LcDamageTypes.THROWN_STAR,
					LcDamageTypes.CONTINUOUS, LcDamageTypes.WORK_RETALIATION, LcDamageTypes.UNOWNED_WORK_RETALIATION)) {
				types.add(family.key(color));
			}
		}
		tag(LcDamageTypeTags.PHYSICS).add(LcDamageTypes.IMPLICIT_RED_SKILL, LcDamageTypes.PLAYER_SKILL_PHYSICS);
		tag(LcDamageTypeTags.EROSION).add(LcDamageTypes.PLAYER_SKILL_EROSION);
		tag(LcDamageTypeTags.UNTYPED_SHIELD).add(LcDamageTypes.IMPLICIT_RED_SKILL);
		tag(LcDamageTypeTags.CAN_HURT_ALLIES);
		var projectile = tag(DamageTypeTags.IS_PROJECTILE).add(LcDamageTypes.MAGIC_STAR);
		var bypassesCooldown = tag(DamageTypeTags.BYPASSES_COOLDOWN).add(LcDamageTypes.MAGIC_STAR,
				LcDamageTypes.SOUL_COMPENSATION, LcDamageTypes.PLAYER_SKILL_PHYSICS, LcDamageTypes.PLAYER_SKILL_EROSION);
		LcDamageTypes.WEAPON_STAR.keys().forEach(projectile::add);
		LcDamageTypes.THROWN_STAR.keys().forEach(projectile::add);
		LcDamageTypes.WEAPON_STAR.keys().forEach(bypassesCooldown::add);
		LcDamageTypes.THROWN_STAR.keys().forEach(bypassesCooldown::add);
		tag(DamageTypeTags.IS_PLAYER_ATTACK).add(LcDamageTypes.PLAYER_SKILL_PHYSICS, LcDamageTypes.PLAYER_SKILL_EROSION);
		var panicCauses = tag(DamageTypeTags.PANIC_CAUSES).add(LcDamageTypes.IMPLICIT_RED_SKILL);
		LcDamageTypes.SKILL.keys().forEach(panicCauses::add);
		LcDamageTypes.WORK_RETALIATION.keys().forEach(panicCauses::add);
		LcDamageTypes.THROWN_STAR.keys().forEach(panicCauses::add);
		tag(DamageTypeTags.BYPASSES_ARMOR).add(LcDamageTypes.SOUL_COMPENSATION);
		var bypassesShield = tag(DamageTypeTags.BYPASSES_SHIELD).add(LcDamageTypes.SOUL_COMPENSATION, LcDamageTypes.CONTINUOUS_DAMAGE);
		LcDamageTypes.CONTINUOUS.keys().forEach(bypassesShield::add);
		LcDamageTypes.UNOWNED_WORK_RETALIATION.keys().forEach(bypassesShield::add);
		tag(DamageTypeTags.BYPASSES_EFFECTS).add(LcDamageTypes.SOUL_COMPENSATION);
		tag(DamageTypeTags.BYPASSES_RESISTANCE).add(LcDamageTypes.SOUL_COMPENSATION);
		tag(DamageTypeTags.BYPASSES_ENCHANTMENTS).add(LcDamageTypes.SOUL_COMPENSATION);
		var noKnockback = tag(DamageTypeTags.NO_KNOCKBACK).add(LcDamageTypes.SOUL_COMPENSATION, LcDamageTypes.CONTINUOUS_DAMAGE);
		LcDamageTypes.CONTINUOUS.keys().forEach(noKnockback::add);
		LcDamageTypes.UNOWNED_WORK_RETALIATION.keys().forEach(noKnockback::add);
		tag(DamageTypeTags.AVOIDS_GUARDIAN_THORNS).add(LcDamageTypes.SOUL_COMPENSATION);
	}
}
