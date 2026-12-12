package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

public interface IWeaponAttackAnimation extends IWeaponComponent {
	LcAnimationDefinitionRef select(Player player, InteractionHand hand);

	default @Nullable LcAnimationInstance play(Player player, InteractionHand hand, ItemStack source) {
		var definition = select(player, hand);
		return definition == null ? null : LcServerAnimations.playHeld(player, definition, hand, source);
	}
}
