package org.unitego.lobecorp.world.entity.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

public record SkillEffectEntry(String event, Identifier type, double amount) {
	public static final Codec<SkillEffectEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("event").forGetter(SkillEffectEntry::event),
			Identifier.CODEC.fieldOf("type").forGetter(SkillEffectEntry::type),
			Codec.doubleRange(0, Double.MAX_VALUE).fieldOf("amount").forGetter(SkillEffectEntry::amount)
	).apply(instance, SkillEffectEntry::new));

	public SkillEffectEntry {
		if (!Double.isFinite(amount) || amount < 0) {
			throw new IllegalArgumentException("Invalid effect amount");
		}
	}
}
