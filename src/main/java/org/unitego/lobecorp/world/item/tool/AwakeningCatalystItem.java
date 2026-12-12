package org.unitego.lobecorp.world.item.tool;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;

public class AwakeningCatalystItem extends Item {
	private final DangerLevel rating;

	public AwakeningCatalystItem(Properties properties, DangerLevel rating) {
		super(properties);
		this.rating = rating;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof ContainmentCoreBlockEntity core)) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		var eggStack = findEgg(player);
		var egg = eggStack.get(LcDataComponents.DORMANT_EGG.get());
		if (egg == null || !core.supervisedBy(level, player.getUUID()) || !core.awaken(level, egg, rating)) {
			player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.AWAKEN_DENIED), true);
			return InteractionResult.FAIL;
		}

		eggStack.shrink(1);
		if (!player.isCreative()) {
			context.getItemInHand().shrink(1);
		}
		return InteractionResult.SUCCESS;
	}

	private static ItemStack findEgg(Player player) {
		var offhand = player.getOffhandItem();
		if (isEgg(offhand)) {
			return offhand;
		}

		for (var stack : player.getInventory()) {
			if (isEgg(stack)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	private static boolean isEgg(ItemStack stack) {
		return stack.getItem() instanceof DormantEggItem && stack.has(LcDataComponents.DORMANT_EGG.get());
	}
}
