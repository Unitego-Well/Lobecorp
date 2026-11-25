package org.unitego.lobecorp.client.animation.player;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.animation.LcHeldWeaponAnimations;

import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HeldAnimationSessionTest {
	@Test
	public void legalOffhandOwnsItsMirroredIdleAndEndsOnStackReplacement() {
		var player = mock(Player.class);
		var baton = new ItemStack(Holder.direct(EgoWeaponItems.DETONATING_BATON.get(), DataComponentMap.EMPTY));
		var off = new ItemStack(Holder.direct(EgoWeaponItems.SOLEMN_LAMENT_WHITE.get(), DataComponentMap.EMPTY));
		off.set(LcDataComponents.WEAPON_SOURCE_ID, UUID.randomUUID());
		when(player.getMainArm()).thenReturn(HumanoidArm.RIGHT);
		when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(baton);
		when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(off);
		when(player.getOffhandItem()).thenReturn(off);
		var binding = LcHeldWeaponAnimations.binding(player);
		assertNotNull(binding);
		assertEquals(HumanoidArm.LEFT, binding.arm());
		assertFalse(binding.paired());
		assertSame(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_IDLE_MIRRORED,
				binding.configuration().select(binding.paired(), binding.arm(), false));
		var track = binding.tracks().iterator().next();
		assertTrue(track.matches(HumanoidArm.LEFT, off.copy()));
		assertFalse(track.matches(HumanoidArm.RIGHT, off));
		var replacement = off.copy();
		replacement.set(LcDataComponents.WEAPON_SOURCE_ID, UUID.randomUUID());
		assertFalse(track.matches(HumanoidArm.LEFT, replacement));
		var anonymous = new LcHeldItemTrack(HumanoidArm.LEFT, off.getItem(), null);
		assertFalse(anonymous.matches(HumanoidArm.LEFT, replacement));
		replacement.remove(LcDataComponents.WEAPON_SOURCE_ID);
		assertFalse(track.matches(HumanoidArm.LEFT, replacement));
		assertTrue(anonymous.matches(HumanoidArm.LEFT, replacement));
		var otherGun = new ItemStack(Holder.direct(EgoWeaponItems.SOLEMN_LAMENT_BLACK.get(), DataComponentMap.EMPTY));
		when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(otherGun);
		var paired = LcHeldWeaponAnimations.binding(player);
		assertNotNull(paired);
		assertTrue(paired.paired());
		assertEquals(2, paired.tracks().size());
		assertTrue(paired.tracks().stream().anyMatch(source -> source.matches(HumanoidArm.RIGHT, otherGun)));
		assertTrue(paired.tracks().contains(track));
	}

	@Test
	public void replacedPlayerGetsFreshSessionForSameUuid() {
		var id = UUID.randomUUID();
		var old = mock(Player.class);
		var replacement = mock(Player.class);
		when(old.getUUID()).thenReturn(id);
		when(replacement.getUUID()).thenReturn(id);
		var first = LcClientHeldWeaponAnimations.sessionFor(old);
		var second = LcClientHeldWeaponAnimations.sessionFor(replacement);
		assertNotSame(first, second);
		assertSame(second, LcClientHeldWeaponAnimations.sessionFor(replacement));
	}
}
