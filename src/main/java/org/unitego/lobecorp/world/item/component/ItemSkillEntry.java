package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;
import org.unitego.lobecorp.world.entity.skill.SkillParameters;
import org.unitego.lobecorp.world.entity.skill.ISkillConfiguration;
import org.unitego.lobecorp.world.entity.skill.IConfigurableSkill;
import org.unitego.lobecorp.world.item.operation.ItemSkillTrigger;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Objects;

public record ItemSkillEntry(Identifier id, UUID installation, int revision, Identifier logic,
                             Optional<ISkillConfiguration> parameters, List<SkillEffectEntry> effects,
                             List<ItemSkillTrigger> triggers, boolean inheritEffects,
                             Optional<Identifier> cooldownGroup) {
	private static final Codec<Identifier> LOGIC_CODEC = Identifier.CODEC.validate(id -> LcRegistries.ENTITY_SKILL.containsKey(id)
			? DataResult.success(id) : DataResult.error(() -> "Unknown skill logic: " + id));
	public static final Codec<ItemSkillEntry> CODEC = LOGIC_CODEC.partialDispatch("logic", entry -> DataResult.success(entry.logic()),
			logic -> LcRegistries.ENTITY_SKILL.containsKey(logic) ? DataResult.success(codec(logic))
					: DataResult.error(() -> "Unknown skill logic: " + logic));

	public ItemSkillEntry {
		effects = List.copyOf(effects);
		triggers = List.copyOf(triggers);
		if (revision < 0) {
			throw new IllegalArgumentException("Negative skill revision");
		}
	}

	private static MapCodec<ItemSkillEntry> codec(Identifier logic) {
		return RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("id").forGetter(ItemSkillEntry::id),
			UUIDUtil.CODEC.fieldOf("installation").forGetter(ItemSkillEntry::installation),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("revision").forGetter(ItemSkillEntry::revision),
			configurationCodec(logic).optionalFieldOf("parameters").forGetter(ItemSkillEntry::parameters),
			SkillEffectEntry.CODEC.listOf().fieldOf("effects").forGetter(ItemSkillEntry::effects),
			ItemSkillTrigger.CODEC.listOf().fieldOf("triggers").forGetter(ItemSkillEntry::triggers),
			Codec.BOOL.fieldOf("inherit_effects").forGetter(ItemSkillEntry::inheritEffects),
			Identifier.CODEC.optionalFieldOf("cooldown_group").forGetter(ItemSkillEntry::cooldownGroup)
		).apply(instance, (id, installation, revision, parameters, effects, triggers, inheritEffects, cooldownGroup) ->
				new ItemSkillEntry(id, installation, revision, logic, parameters, effects, triggers, inheritEffects, cooldownGroup)));
	}

	private static Codec<ISkillConfiguration> configurationCodec(Identifier logic) {
		var definition = Objects.requireNonNull(LcRegistries.ENTITY_SKILL.getValue(logic), "Unknown skill logic: " + logic);
		if (definition.logic() instanceof IConfigurableSkill<?> configurable) {
			return configurationCodec(configurable);
		}
		return SkillParameters.CODEC.flatComapMap(value -> value, value -> value instanceof SkillParameters timing
				? DataResult.success(timing) : DataResult.error(() -> "Skill configuration does not match logic: " + logic));
	}

	private static <C extends ISkillConfiguration> Codec<ISkillConfiguration> configurationCodec(IConfigurableSkill<C> logic) {
		return logic.configurationCodec().flatComapMap(value -> value, value -> {
			if (logic.configurationType().isInstance(value)) {
				return DataResult.success(logic.configurationType().cast(value));
			}
			return DataResult.error(() -> "Skill configuration type mismatch");
		});
	}

	public static ItemSkillEntry preset(Identifier id, Identifier logic) {
		return new ItemSkillEntry(id, UUID.nameUUIDFromBytes(id.toString()
				.getBytes(StandardCharsets.UTF_8)), 0, logic, Optional.empty(), List.of(), List.of(), true, Optional.empty());
	}

	public ItemSkillEntry configure(ISkillConfiguration value) {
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
		if (effects.stream().anyMatch(effect -> !effect.type().isBound())) {
			return Optional.empty();
		}
		return definition().filter(skill -> parameters.isEmpty() || (skill.logic() instanceof IConfigurableSkill<?> configurable
				? configurable.configurationType().isInstance(parameters.get()) : parameters.get() instanceof SkillParameters))
				.map(skill -> new ConfiguredSkill(skill, this, scope));
	}
}
