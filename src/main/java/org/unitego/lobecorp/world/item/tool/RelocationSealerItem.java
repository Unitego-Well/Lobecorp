package org.unitego.lobecorp.world.item.tool;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;

public class RelocationSealerItem extends Item {
	public RelocationSealerItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof ContainmentCoreBlockEntity core)) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		var egg = core.supervisedBy(level, player.getUUID()) ? core.relocate(level).orElse(null) : null;
		if (egg == null) {
			player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.RELOCATION_DENIED), true);
			return InteractionResult.FAIL;
		}

		DormantEggItem.give(player, egg);
		return InteractionResult.SUCCESS;
	}
}
