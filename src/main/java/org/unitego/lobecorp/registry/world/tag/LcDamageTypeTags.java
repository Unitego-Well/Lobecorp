package org.unitego.lobecorp.registry.world.tag;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import org.unitego.seedoflight.SeedOfLight;

public interface LcDamageTypeTags {
	TagKey<DamageType> PHYSICS = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("physics"));
	TagKey<DamageType> SPIRIT = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("spirit"));
	TagKey<DamageType> EROSION = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("erosion"));
	TagKey<DamageType> THE_SOUL = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("the_soul"));
	TagKey<DamageType> CAN_HURT_ALLIES = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("can_hurt_allies"));
	TagKey<DamageType> UNTYPED_SHIELD = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("untyped_shield"));
}
