package org.unitego.lobecorp.api.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

import java.util.function.Consumer;

public interface IEquipmentSkillProvider {
	void collectSkills(LivingEntity owner, InteractionHand hand, ItemStack stack, Consumer<IEntitySkill<?>> collector);
}
