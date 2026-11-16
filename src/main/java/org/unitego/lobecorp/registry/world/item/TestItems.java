package org.unitego.lobecorp.registry.world.item;

import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.entity.skill.SuspendedBellSkills;
import org.unitego.lobecorp.registry.world.entity.skill.EgoWeaponSkills;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.component.WeaponDamageTypes;
import org.unitego.lobecorp.world.item.component.equipment.RepeatedAttackComponent;
import org.unitego.lobecorp.world.item.component.equipment.ItemHandType;
import org.unitego.lobecorp.world.item.component.equipment.TargetFilterComponent;
import org.unitego.lobecorp.world.item.component.equipment.WeaponVisuals;
import org.unitego.lobecorp.world.item.equipment.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.equipment.weapon.SuspendedBellItem;

import java.util.List;

public interface TestItems {
	DeferredRegister.Items REGISTER = DeferredRegister.createItems(Lobecorp.NAMESPACE);
	DeferredItem<EgoWeaponItem> SUSPENDED_BELL = register(
			"suspended_bell_weapon", "Suspended Bell (Test)", "悬钟（测试）",
			new EgoWeaponItem.Builder("suspended_bell_weapon", EgoWeaponSkills.SUSPENDED_BELL_ATTACK, EgoWeaponSkills.SUSPENDED_BELL_AIM)
					.component(ItemHandType.SINGLE_HAND)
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
							"brace", "reel", "recall", "dive", "land", "kick", "air_swing"))
							.withTexture(Identifier.withDefaultNamespace("textures/block/gold_block.png")))
					.factory(SuspendedBellItem::new));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredItem<EgoWeaponItem> register(String name, String enUs, String zhCn,
			java.util.function.Function<net.minecraft.world.item.Item.Properties, ? extends EgoWeaponItem> factory) {
		return LcItems.register(REGISTER, name, enUs, zhCn, factory);
	}
}
