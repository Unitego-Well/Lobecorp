package org.unitego.lobecorp.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.encounter.EncounterDefinition;
import org.unitego.lobecorp.world.entity.damage.PanicType;
import org.unitego.lobecorp.world.entity.damage.SoulType;
import org.unitego.lobecorp.world.entity.damage.continuous.ContinuousDamageType;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageActionType;
import org.unitego.lobecorp.world.entity.skill.EntitySkillGroup;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.ISkillEffect;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

public interface LcRegistrieKeys {
	ResourceKey<Registry<PanicType>> PANIC_TYPE = ResourceKey.createRegistryKey(Lobecorp.id("panic_type"));
	ResourceKey<Registry<SoulType>> SOUL_TYPE = ResourceKey.createRegistryKey(Lobecorp.id("soul_type"));
	ResourceKey<Registry<ISkillEffect>> SKILL_EFFECT =
			ResourceKey.createRegistryKey(Lobecorp.id("skill_effect"));
	ResourceKey<Registry<VirtualEntityType<?>>> VIRTUAL_ENTITY_TYPE =
			ResourceKey.createRegistryKey(Lobecorp.id("virtual_entity_type"));
	ResourceKey<Registry<ContinuousDamageType>> CONTINUOUS_DAMAGE_TYPE = ResourceKey.createRegistryKey(Lobecorp.id("continuous_damage_type"));
	ResourceKey<Registry<DamageActionType>> DAMAGE_ACTION_TYPE = ResourceKey.createRegistryKey(Lobecorp.id("damage_action_type"));
	ResourceKey<Registry<IEntitySkill<?>>> ENTITY_SKILL = ResourceKey.createRegistryKey(Lobecorp.id("entity_skill"));
	ResourceKey<Registry<EntitySkillGroup>> ENTITY_SKILL_GROUP = ResourceKey.createRegistryKey(Lobecorp.id("entity_skill_group"));
	ResourceKey<Registry<EncounterDefinition<?>>> ENCOUNTER = ResourceKey.createRegistryKey(Lobecorp.id("encounter"));
	ResourceKey<Registry<AbnormalityDefinition>> ABNORMALITY = ResourceKey.createRegistryKey(Lobecorp.id("abnormality"));
}
