package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public record TargetFilterComponent(Mode mode) implements IWeaponComponent {
	public static boolean allowsFriendlyFire(IEgoWeapon weapon) {
		return weapon.component(TargetFilterComponent.class).filter(filter -> filter.mode == Mode.FRIENDLY_FIRE).isPresent();
	}

	public boolean accepts(LivingEntity owner, LivingEntity target) {
		return switch (mode) {
			case NORMAL -> CombatUtil.canTarget(owner, target);
			case FRIENDLY_FIRE -> owner != target && CombatUtil.canTargetInLevel(owner.level(), target);
			case HOSTILE -> CombatUtil.canTarget(owner, target)
					&& (target instanceof Enemy || target == owner.getLastHurtByMob() || CombatUtil.isEnemy(owner, target));
		};
	}

	public enum Mode {
		NORMAL, HOSTILE, FRIENDLY_FIRE
	}
}
