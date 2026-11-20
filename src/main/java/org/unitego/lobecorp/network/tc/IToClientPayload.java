package org.unitego.lobecorp.network.tc;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.network.IToPayload;

public interface IToClientPayload extends IToPayload {
	void work(IPayloadContext context, Player player);

	@Override
	default void work(IPayloadContext context) {
		var player = context.player();

		if (player.level().isClientSide()) {
			work(context, player);
		}
	}
}
