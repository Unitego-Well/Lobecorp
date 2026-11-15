package org.unitego.lobecorp.registry.world.entity.skill;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.equipment.SuspendedBellSkill;

public interface SuspendedBellSkills {
	int FULL_CHARGE_TICKS = 20;
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Player>> ACTION = LcEntitySkills.register(
			"suspended_bell", "Suspended Bell", "悬钟",
			SuspendedBellSkill::new, properties -> properties
					.group(LcEntitySkillGroups.WEAPON)
					.windupTicks(4)
					.durationTicks(8)
					.recoveryTicks(6));

	static void init() {
	}
}
