package org.unitego.lobecorp.registry.world.item;

import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.entity.skill.SuspendedBellSkills;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;
import org.unitego.lobecorp.world.item.component.equipment.RepeatedAttackComponent;
import org.unitego.lobecorp.world.item.component.equipment.TargetFilterComponent;
import org.unitego.lobecorp.world.item.component.equipment.WeaponVisuals;
import org.unitego.lobecorp.world.item.equipment.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.equipment.weapon.SuspendedBellItem;

import java.util.List;

public interface TestItems {
	DeferredItem<EgoWeaponItem> SUSPENDED_BELL = LcItems.register(
			LcItems.REGISTER, "suspended_bell_weapon", "Suspended Bell (Test)", "悬钟（测试）",
			new EgoWeaponItem.Builder("suspended_bell_weapon")
					.level(DangerLevel.ZAYIN)
					.damage(6)
					.speed(2)
					.requirements(VirtueRequirements.NONE)
					.damageTypes(new WeaponDamageTypes(List.of(LcDamageType.PHYSICS), WeaponDamageTypes.Selection.FIXED))
					.attack(new SkillAttackDefinition(4, SuspendedBellSkills.ACTION, SuspendedBellSkills.ACTION))
					.component(new RepeatedAttackComponent(1))
					.component(new TargetFilterComponent(TargetFilterComponent.Mode.NORMAL))
					.component(new WeaponVisuals(false, true, false, List.of(
							"a1", "a2", "c1", "charge", "spin", "fold", "throw", "ground_cast",
							"brace", "reel", "recall", "dive", "land", "kick", "air_swing")))
					.factory(SuspendedBellItem::new));

	static void init() {
	}
}
