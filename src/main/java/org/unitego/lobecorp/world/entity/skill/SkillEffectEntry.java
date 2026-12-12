package org.unitego.lobecorp.world.entity.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.registry.LcRegistrieKeys;

public record SkillEffectEntry(String event, DeferredHolder<ISkillEffect, ISkillEffect> type, double amount) {
	private static final Codec<DeferredHolder<ISkillEffect, ISkillEffect>> TYPE_CODEC = Identifier.CODEC.xmap(
			id -> DeferredHolder.create(LcRegistrieKeys.SKILL_EFFECT, id), DeferredHolder::getId);
	public static final Codec<SkillEffectEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("event").forGetter(SkillEffectEntry::event),
			TYPE_CODEC.fieldOf("type").forGetter(SkillEffectEntry::type),
			Codec.doubleRange(0, Double.MAX_VALUE).fieldOf("amount").forGetter(SkillEffectEntry::amount)
	).apply(instance, SkillEffectEntry::new));

	public SkillEffectEntry {
		if (!Double.isFinite(amount) || amount < 0) {
			throw new IllegalArgumentException("Invalid effect amount");
		}
	}
}
