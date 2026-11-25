package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.WeaponAttackDefinition.HandPolicy;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class WeaponShotContractTest {
	@Test
	public void fiveArgumentExtensionReceivesTheOriginalHandAndPlanFromEitherEntry() {
		var level = mock(ServerLevel.class);
		var owner = mock(LivingEntity.class);
		var weapon = mock(IEgoWeapon.class);
		var plan = new WeaponAttackPlan(List.of(6F), List.of(LcDamageType.PHYSICS));
		var hands = new ArrayList<InteractionHand>();
		IWeaponShot extension = (_, _, _, hand, received) -> {
			hands.add(hand);
			assertSame(plan, received);
		};
		when(weapon.plan(same(owner), eq(6F), any(ItemStack.class))).thenReturn(plan);
		extension.shoot(level, owner, weapon, InteractionHand.MAIN_HAND, plan);
		new RangedAttackDefinition(10, extension, HandPolicy.BOTH, false)
				.shoot(level, owner, weapon, InteractionHand.OFF_HAND, new ItemStack(Holder.direct(Items.STICK, DataComponentMap.EMPTY)), 6F);
		assertEquals(List.of(InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND), hands);
	}

	@Test
	public void shotUsesTheSameSnapshotAsPlanningEvenIfTheHeldStackChanges() {
		var level = mock(ServerLevel.class);
		var owner = mock(LivingEntity.class);
		var weapon = mock(IEgoWeapon.class);
		var item = Holder.direct(Items.STICK, DataComponentMap.EMPTY);
		var original = new ItemStack(item, 3);
		var replacement = new ItemStack(item, 1);
		var planned = new ArrayList<ItemStack>();
		var fired = new ArrayList<ItemStack>();
		var plan = new WeaponAttackPlan(List.of(7F), List.of(LcDamageType.EROSION));
		when(weapon.plan(same(owner), eq(7F), any(ItemStack.class))).thenAnswer(call -> {
			planned.add(call.getArgument(2, ItemStack.class));
			original.setCount(2);
			return plan;
		});
		when(owner.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(replacement);
		IWeaponShot.WithSource shot = (_, _, _, hand, stack, received) -> {
			assertEquals(InteractionHand.OFF_HAND, hand);
			assertSame(plan, received);
			fired.add(stack);
		};
		new RangedAttackDefinition(10, shot, HandPolicy.BOTH, false)
				.shoot(level, owner, weapon, InteractionHand.OFF_HAND, original, 7F);
		assertSame(planned.getFirst(), fired.getFirst());
		assertNotSame(original, fired.getFirst());
		assertEquals(3, fired.getFirst().getCount());
		verify(owner, never()).getItemInHand(any());

		shot.shoot(level, owner, weapon, InteractionHand.OFF_HAND, plan);
		replacement.setCount(0);
		assertEquals(1, fired.getLast().getCount());
	}
}
