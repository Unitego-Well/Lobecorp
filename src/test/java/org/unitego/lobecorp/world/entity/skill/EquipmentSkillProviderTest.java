package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.item.IEquipmentSkillProvider;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.skill.LcEntitySkillGroups;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;

import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

public class EquipmentSkillProviderTest {
	@Test
	public void nonWeaponProviderAddsASkillAndTheEntityOverrideCanRemoveIt() {
		var owner = owner();
		var item = mock(Item.class, withSettings().extraInterfaces(IEquipmentSkillProvider.class));
		var provider = (IEquipmentSkillProvider) item;
		var stack = new ItemStack(Holder.direct(item, DataComponentMap.EMPTY));
		IEntitySkill<?> skill = mock(IEntitySkill.class);
		when(owner.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(stack);
		doAnswer(call -> {
			Consumer<IEntitySkill<?>> collector = call.getArgument(3);
			collector.accept(skill);
			return null;
		}).when(provider).collectSkills(same(owner), eq(InteractionHand.MAIN_HAND), same(stack), any());

		assertTrue(EntitySkillUtil.getSkills(owner).contains(skill));
		when(owner.getData(LcAttachmentTypes.ENTITY_SKILLS)).thenReturn(new EntitySkillState(Map.of(skill, false)));
		assertFalse(EntitySkillUtil.getSkills(owner).contains(skill));
	}

	@Test
	public void mainHandOnlyWeaponDoesNotProvideSkillsFromTheOffhand() {
		var owner = owner();
		var item = mock(Item.class, withSettings().extraInterfaces(IEgoWeapon.class));
		var weapon = (IEgoWeapon) item;
		var stack = new ItemStack(Holder.direct(item, DataComponentMap.EMPTY));
		when(weapon.attackDefinition()).thenReturn(new MeleeAttackDefinition(2));
		when(owner.getOffhandItem()).thenReturn(stack);
		when(owner.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(stack);

		EntitySkillUtil.getSkills(owner);

		verify(weapon, never()).collectSkills(any(), any(), any(), any());
	}

	private static LivingEntity owner() {
		var owner = mock(LivingEntity.class);
		when(owner.getType()).thenAnswer(call -> EntityType.PIG);
		when(owner.getItemInHand(any())).thenReturn(ItemStack.EMPTY);
		when(owner.getOffhandItem()).thenReturn(ItemStack.EMPTY);
		when(owner.getData(LcAttachmentTypes.ENTITY_SKILLS)).thenReturn(EntitySkillState.empty());
		when(owner.getData(LcAttachmentTypes.ENTITY_SKILL_GROUPS)).thenReturn(Map.of(
				LcEntitySkillGroups.CURRENT.get(), 1, LcEntitySkillGroups.PASSIVE.get(), 1, LcEntitySkillGroups.WEAPON.get(), 1));
		return owner;
	}
}
