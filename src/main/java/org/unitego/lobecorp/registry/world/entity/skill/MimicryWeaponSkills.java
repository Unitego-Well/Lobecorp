package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.weapon.MimicrySkill;

public interface MimicryWeaponSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ATTACK = register(
			"equipment/mimicry_weapon/attack", "Mimicry Attack", "拟态攻击", false);
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> GUARD = register(
			"equipment/mimicry_weapon/guard", "Mimicry Guard", "拟态格挡", true);

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> register(
			String name, String english, String chinese, boolean guard) {
		var holder = REGISTER.register(name, id -> {
			var properties = new EntitySkill.Properties().id(id)
					.group(LcEntitySkillGroups.WEAPON)
					.durationTicks(-1)
					.recoveryTicks(guard ? 0 : 2)
					.cooldownTicks(guard ? 60 : 0)
					.sequenceCooldown(0);
			return properties.wrap(new MimicrySkill(properties, guard));
		});
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), english, chinese);
		return holder;
	}
}
