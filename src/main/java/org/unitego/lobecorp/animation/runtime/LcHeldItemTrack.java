package org.unitego.lobecorp.animation.runtime;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;

import java.util.Objects;
import java.util.UUID;

public record LcHeldItemTrack(HumanoidArm arm, Item item, @Nullable UUID sourceId) {
	public static HumanoidArm arm(Player player, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
	}

	public static LcHeldItemTrack capture(HumanoidArm arm, ItemStack stack) {
		return new LcHeldItemTrack(arm, stack.getItem(), stack.get(LcDataComponents.WEAPON_SOURCE_ID));
	}

	public boolean matches(HumanoidArm renderedArm, ItemStack stack) {
		return !stack.isEmpty() && arm == renderedArm && stack.is(item)
				&& Objects.equals(sourceId, stack.get(LcDataComponents.WEAPON_SOURCE_ID));
	}
}
