package org.unitego.lobecorp.events;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.registry.world.damage.DamageActions;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class ContinuousDamageActionEvents {
	@SubscribeEvent
	public static void jump(LivingEvent.LivingJumpEvent event) {
		ContinuousDamages.report(event.getEntity(), DamageActions.JUMP, "", 1);
	}

	@SubscribeEvent
	public static void toss(ItemTossEvent event) {
		if (!event.isCanceled()) {
			ContinuousDamages.report(event.getPlayer(), DamageActions.ITEM_DROP, "", 1);
			ContinuousDamages.report(event.getPlayer(), DamageActions.ITEM, "", 1);
		}
	}

	@SubscribeEvent
	public static void opened(PlayerContainerEvent.Open event) {
		ContinuousDamages.report(event.getEntity(), DamageActions.CONTAINER_OPEN, "", 1);
	}

	@SubscribeEvent
	public static void closed(PlayerContainerEvent.Close event) {
		ContinuousDamages.report(event.getEntity(), DamageActions.CONTAINER_CLOSE, "", 1);
	}
}
