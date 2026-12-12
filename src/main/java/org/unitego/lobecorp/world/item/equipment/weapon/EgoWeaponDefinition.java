package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.WeaponAttackDefinition;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public record EgoWeaponDefinition(List<IWeaponComponent> components, WeaponAttackDefinition attack,
                                  Supplier<? extends IEntitySkill<Player>> attackSkill,
                                  Supplier<? extends IEntitySkill<Player>> aimSkill,
                                  Map<ItemOperation, ItemOperationBinding> triggers,
                                  Map<EgoWeaponItem.Trigger, EgoWeaponItem.SkillBinding> triggeredSkills) {
	public EgoWeaponDefinition {
		components = List.copyOf(components);
		triggers = Map.copyOf(triggers);
		triggeredSkills = Map.copyOf(triggeredSkills);
	}
}
