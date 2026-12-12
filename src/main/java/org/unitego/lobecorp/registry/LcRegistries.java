package org.unitego.lobecorp.registry;

import net.minecraft.core.Registry;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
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

public interface LcRegistries {
	Registry<PanicType> PANIC_TYPE = new RegistryBuilder<>(LcRegistrieKeys.PANIC_TYPE).sync(true).create();
	Registry<SoulType> SOUL_TYPE = new RegistryBuilder<>(LcRegistrieKeys.SOUL_TYPE).sync(true).create();
	Registry<ISkillEffect> SKILL_EFFECT =
			new RegistryBuilder<>(LcRegistrieKeys.SKILL_EFFECT).sync(true).create();
	Registry<VirtualEntityType<?>> VIRTUAL_ENTITY_TYPE =
			new RegistryBuilder<>(LcRegistrieKeys.VIRTUAL_ENTITY_TYPE).sync(true).create();
	Registry<ContinuousDamageType> CONTINUOUS_DAMAGE_TYPE = new RegistryBuilder<>(LcRegistrieKeys.CONTINUOUS_DAMAGE_TYPE).sync(true).create();
	Registry<DamageActionType> DAMAGE_ACTION_TYPE = new RegistryBuilder<>(LcRegistrieKeys.DAMAGE_ACTION_TYPE).sync(true).create();
	Registry<IEntitySkill<?>> ENTITY_SKILL = new RegistryBuilder<>(LcRegistrieKeys.ENTITY_SKILL)
			.sync(true).create();
	Registry<EntitySkillGroup> ENTITY_SKILL_GROUP = new RegistryBuilder<>(LcRegistrieKeys.ENTITY_SKILL_GROUP)
			.sync(true).create();
	Registry<EncounterDefinition<?>> ENCOUNTER = new RegistryBuilder<>(LcRegistrieKeys.ENCOUNTER)
			.sync(true).create();
	Registry<AbnormalityDefinition> ABNORMALITY = new RegistryBuilder<>(LcRegistrieKeys.ABNORMALITY).create();

	static void registerRegistry(NewRegistryEvent event) {
		event.register(PANIC_TYPE);
		event.register(SOUL_TYPE);
		event.register(SKILL_EFFECT);
		event.register(VIRTUAL_ENTITY_TYPE);
		event.register(CONTINUOUS_DAMAGE_TYPE);
		event.register(DAMAGE_ACTION_TYPE);
		event.register(ENTITY_SKILL_GROUP);
		event.register(ENTITY_SKILL);
		event.register(ENCOUNTER);
		event.register(ABNORMALITY);
	}
}
