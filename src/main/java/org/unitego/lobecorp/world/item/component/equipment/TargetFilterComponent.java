package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;

public record TargetFilterComponent(Mode mode) implements IWeaponComponent {
	public boolean accepts(LivingEntity owner, LivingEntity target) {
		return switch (mode) {
			case NORMAL -> CombatUtil.canTarget(owner, target);
			case HOSTILE -> CombatUtil.canTarget(owner, target)
					&& (target instanceof Enemy || target == owner.getLastHurtByMob() || CombatUtil.isEnemy(owner, target));
		};
	}

	public enum Mode {
		NORMAL, HOSTILE
	}
}
