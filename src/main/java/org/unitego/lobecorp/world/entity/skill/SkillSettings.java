package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

public record SkillSettings(Identifier id, SkillParameters parameters, Supplier<EntitySkillGroup> group,
                            boolean mutuallyExclusive, boolean overridable, boolean interrupts,
                            boolean locksNavigation, boolean locksMovement,
                            Set<EntitySkillRuntime.SkillState> interruptible,
                            @Nullable ToIntFunction<EntitySkillRuntime<?>> completionCooldown,
                            int cancellationCooldown, List<SkillEffectEntry> effects, int sequenceCooldown,
                            @Nullable String descriptionKey) {
	public SkillSettings {
		interruptible = Set.copyOf(interruptible);
		effects = List.copyOf(effects);
	}

	public static SkillSettings of(IEntitySkill<?> skill) {
		if (skill instanceof ConfiguredSkill<?> configured) {
			return configured.settings();
		}
		return new SkillSettings(skill.id(), SkillParameters.of(skill), skill::group, skill.mutuallyExclusive(),
				true, skill.interruptsSkills(), skill.locksNavigation(), skill.locksMovement(), Set.of(), null, -1, List.of(), 0,
				skill.descriptionKey());
	}
}
