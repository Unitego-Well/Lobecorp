package org.unitego.lobecorp.util.entity.skill;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.item.component.equipment.AttackCadenceComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

/// 武器技能共用的攻速时间倍率：当前攻速除以武器基础攻速；缺少武器或攻速组件时不缩放。
public final class WeaponTimeScaleUtil {
	private static final double MINIMUM = .05;

	private WeaponTimeScaleUtil() {
	}

	public static double attackSpeed(LivingEntity owner, EntitySkillRuntime<?> runtime) {
		var source = runtime.weaponSource();
		return source == null ? 1.0 : attackSpeed(owner, source.weapon());
	}

	public static double attackSpeed(LivingEntity owner, IEgoWeapon weapon) {
		var cadence = weapon.component(AttackCadenceComponent.class);
		if (cadence.isEmpty() || owner.getAttribute(Attributes.ATTACK_SPEED) == null) {
			return 1.0;
		}
		return Math.max(MINIMUM, owner.getAttributeValue(Attributes.ATTACK_SPEED) / cadence.get().baseSpeed());
	}
}
