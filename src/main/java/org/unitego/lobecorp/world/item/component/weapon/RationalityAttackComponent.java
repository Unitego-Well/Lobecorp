package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;

import java.util.ArrayList;
import java.util.List;

/// 保留现有迁移的阈值等号处理；原说明未定义的等号边界另列待确认，不扩展伤害规则。
public record RationalityAttackComponent(List<DamageRoll> strikes, float secondThreshold,
                                         float thirdThreshold) implements IWeaponPattern {
	public RationalityAttackComponent {
		strikes = List.copyOf(strikes);
		if (strikes.size() != 3 || secondThreshold < 0 || thirdThreshold <= secondThreshold || thirdThreshold > 1) {
			throw new IllegalArgumentException("Invalid rationality attack");
		}
	}

	@Override
	public WeaponAttackPlan plan(LivingEntity owner, float damage, List<LcDamageType> channels) {
		float maximum = owner.lobecorp$getMaxRationality();
		float ratio = maximum > 0 ? owner.lobecorp$getRationality() / maximum : 0;
		int count = ratio < secondThreshold ? 1 : ratio < thirdThreshold ? 2 : 3;
		var amounts = new ArrayList<Float>();
		for (int index = 0; index < count; index++) {
			amounts.add(strikes.get(index).roll(owner.getRandom()));
		}
		return new WeaponAttackPlan(amounts, channels);
	}
}
