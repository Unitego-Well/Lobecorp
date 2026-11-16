package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

public interface IWeaponAttackAnimation extends IWeaponComponent {
	LcAnimationDefinitionRef select(Player player, InteractionHand hand);
}
