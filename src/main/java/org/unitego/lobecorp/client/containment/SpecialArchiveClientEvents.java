package org.unitego.lobecorp.client.containment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.block.LcBlocks;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class SpecialArchiveClientEvents {
	@SubscribeEvent
	public static void onUse(PlayerInteractEvent.RightClickBlock event) {
		var level = event.getLevel();
		if (level.isClientSide() && event.getHand() == InteractionHand.MAIN_HAND && !event.getEntity().isSpectator()
				&& level.getBlockState(event.getPos()).is(LcBlocks.SPECIAL_ARCHIVE_TERMINAL.get())) {
			ContainmentClient.openSpecialArchive();
			event.setCancellationResult(InteractionResult.SUCCESS);
			event.setCanceled(true);
		}
	}
}
