package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.equipment.SuspendedBellSkill;

public interface SuspendedBellSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	int FULL_CHARGE_TICKS = 20;
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ACTION = register(
			"suspended_bell", "Suspended Bell", "悬钟",
			SuspendedBellSkill::new, properties -> properties
					.group(LcEntitySkillGroups.WEAPON)
					.windupTicks(4)
					.durationTicks(8)
					.recoveryTicks(6));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> register(
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<Player>> factory,
			UnaryOperator<EntitySkill.Properties> properties) {
		var holder = REGISTER.register(name, id -> {
			var configuration = properties.apply(new EntitySkill.Properties()).id(id);
			return configuration.wrap(factory.apply(configuration));
		});
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), enUs, zhCn);
		return holder;
	}
}
