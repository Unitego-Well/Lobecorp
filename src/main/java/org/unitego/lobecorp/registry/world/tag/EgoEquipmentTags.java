package org.unitego.lobecorp.registry.world.tag;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.resources.Identifier;

public interface EgoEquipmentTags {
	TagKey<DamageType> MANAGED_ATTACK = TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("ego_equipment", "ego_managed_attack"));
	TagKey<DamageType> NATIVE_ATTACK = TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("ego_equipment", "ego_native_attack"));
}
