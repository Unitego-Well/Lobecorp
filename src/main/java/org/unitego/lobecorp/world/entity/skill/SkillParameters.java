package org.unitego.lobecorp.world.entity.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SkillParameters(int windup, int duration, int recovery, int cooldown) implements ISkillConfiguration {
	public static final MapCodec<SkillParameters> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("windup").forGetter(SkillParameters::windup),
			Codec.intRange(-1, Integer.MAX_VALUE).fieldOf("duration").forGetter(SkillParameters::duration),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("recovery").forGetter(SkillParameters::recovery),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("cooldown").forGetter(SkillParameters::cooldown)
	).apply(instance, SkillParameters::new));
	public static final Codec<SkillParameters> CODEC = MAP_CODEC.codec();

	public SkillParameters {
		if (windup < 0 || duration < -1 || recovery < 0 || cooldown < 0) {
			throw new IllegalArgumentException("Invalid skill timing");
		}
	}

	public static SkillParameters of(IEntitySkill<?> skill) {
		return new SkillParameters(skill.windupTicks(), skill.durationTicks(),
				skill.recoveryTicks(), skill.cooldownTicks());
	}

	@Override
	public SkillParameters timing() {
		return this;
	}
}
