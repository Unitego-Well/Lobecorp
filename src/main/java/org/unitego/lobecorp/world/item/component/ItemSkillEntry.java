package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;
import org.unitego.lobecorp.world.entity.skill.SkillParameters;
import org.unitego.lobecorp.world.item.operation.ItemSkillTrigger;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record ItemSkillEntry(Identifier id, UUID installation, int revision, Identifier logic,
                             Optional<SkillParameters> parameters, List<SkillEffectEntry> effects,
                             List<ItemSkillTrigger> triggers, boolean inheritEffects,
                             Optional<Identifier> cooldownGroup) {
	public static final Codec<ItemSkillEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.fieldOf("id").forGetter(ItemSkillEntry::id),
			UUIDUtil.CODEC.fieldOf("installation").forGetter(ItemSkillEntry::installation),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("revision").forGetter(ItemSkillEntry::revision),
			Identifier.CODEC.fieldOf("logic").forGetter(ItemSkillEntry::logic),
			SkillParameters.CODEC.optionalFieldOf("parameters").forGetter(ItemSkillEntry::parameters),
			SkillEffectEntry.CODEC.listOf().fieldOf("effects").forGetter(ItemSkillEntry::effects),
			ItemSkillTrigger.CODEC.listOf().fieldOf("triggers").forGetter(ItemSkillEntry::triggers),
			Codec.BOOL.fieldOf("inherit_effects").forGetter(ItemSkillEntry::inheritEffects),
			Identifier.CODEC.optionalFieldOf("cooldown_group").forGetter(ItemSkillEntry::cooldownGroup)
	).apply(instance, ItemSkillEntry::new));

	public ItemSkillEntry {
		effects = List.copyOf(effects);
		triggers = List.copyOf(triggers);
		if (revision < 0) {
			throw new IllegalArgumentException("Negative skill revision");
		}
	}

	public static ItemSkillEntry preset(Identifier id, Identifier logic) {
		return new ItemSkillEntry(id, UUID.nameUUIDFromBytes(id.toString()
				.getBytes(java.nio.charset.StandardCharsets.UTF_8)), 0, logic, Optional.empty(), List.of(), List.of(), true, Optional.empty());
	}

	public ItemSkillEntry configure(SkillParameters value) {
		return new ItemSkillEntry(id, installation, Math.incrementExact(revision), logic, Optional.of(value), effects, triggers, inheritEffects, cooldownGroup);
	}

	public ItemSkillEntry withEffects(List<SkillEffectEntry> value) {
		return new ItemSkillEntry(id, installation, Math.incrementExact(revision), logic, parameters, value, triggers, false, cooldownGroup);
	}

	public ItemSkillEntry withTriggers(List<ItemSkillTrigger> value) {
		return new ItemSkillEntry(id, installation, Math.incrementExact(revision), logic, parameters, effects, value, inheritEffects, cooldownGroup);
	}

	public ItemSkillEntry withCooldownGroup(Identifier group) {
		return new ItemSkillEntry(id, installation, Math.incrementExact(revision), logic, parameters, effects, triggers,
				inheritEffects, Optional.of(group));
	}

	public ItemSkillEntry installed() {
		return new ItemSkillEntry(id, UUID.randomUUID(), 0, logic, parameters, effects, triggers, inheritEffects, cooldownGroup);
	}

	public Optional<IEntitySkill<?>> definition() {
		return Optional.ofNullable(LcRegistries.ENTITY_SKILL.getValue(logic));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public Optional<IEntitySkill<?>> resolve() {
		return resolve(logic);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public Optional<IEntitySkill<?>> resolve(Identifier scope) {
		if (effects.stream().anyMatch(effect -> !LcRegistries.SKILL_EFFECT.containsKey(effect.type()))) {
			return Optional.empty();
		}
		return definition().map(skill -> new ConfiguredSkill(skill, this, scope));
	}
}
