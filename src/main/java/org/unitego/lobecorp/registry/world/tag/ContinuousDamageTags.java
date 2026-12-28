package org.unitego.lobecorp.registry.world.tag;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import org.unitego.seedoflight.SeedOfLight;

public interface ContinuousDamageTags {
	/// 运行时只加到本次DamageSource，不给整个基础伤害类型永久加标签。
	TagKey<DamageType> CONTINUOUS = TagKey.create(Registries.DAMAGE_TYPE, SeedOfLight.id("continuous_damage"));
}
