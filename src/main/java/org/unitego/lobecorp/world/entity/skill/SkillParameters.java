package org.unitego.lobecorp.world.entity.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SkillParameters(int windup, int duration, int recovery, int cooldown, String action, double range) {
	public static final Codec<SkillParameters> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("windup").forGetter(SkillParameters::windup),
			Codec.intRange(-1, Integer.MAX_VALUE).fieldOf("duration").forGetter(SkillParameters::duration),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("recovery").forGetter(SkillParameters::recovery),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("cooldown").forGetter(SkillParameters::cooldown),
			Codec.STRING.fieldOf("action").forGetter(SkillParameters::action),
			Codec.doubleRange(0, Double.MAX_VALUE).fieldOf("range").forGetter(SkillParameters::range)
	).apply(instance, SkillParameters::new));

	public SkillParameters {
		if (windup < 0 || duration < -1 || recovery < 0 || cooldown < 0 || !Double.isFinite(range) || range < 0) {
			throw new IllegalArgumentException("Invalid skill timing");
		}
	}

	public static SkillParameters of(IEntitySkill<?> skill) {
		return new SkillParameters(skill.windupTicks(), skill.durationTicks(),
				skill.recoveryTicks(), skill.cooldownTicks(), "", 0);
	}
}
