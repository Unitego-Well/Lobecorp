package org.unitego.lobecorp.world.entity.skill.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.unitego.lobecorp.world.entity.skill.ISkillConfiguration;
import org.unitego.lobecorp.world.entity.skill.SkillParameters;

public record SuspendedBellParameters(SkillParameters timing, SuspendedBellMotion motion, double range) implements ISkillConfiguration {
	public static final Codec<SuspendedBellParameters> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			SkillParameters.CODEC.fieldOf("timing").forGetter(SuspendedBellParameters::timing),
			SuspendedBellMotion.CODEC.fieldOf("motion").forGetter(SuspendedBellParameters::motion),
			Codec.doubleRange(0, Double.MAX_VALUE).fieldOf("range").forGetter(SuspendedBellParameters::range)
	).apply(instance, SuspendedBellParameters::new));

	public SuspendedBellParameters {
		if (!Double.isFinite(range) || range < 0) {
			throw new IllegalArgumentException("Invalid suspended bell range");
		}
	}
}
