package org.unitego.lobecorp.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import top.theillusivec4.curios.api.CuriosApi;

public final class CurioFixture {
	private CurioFixture() {}

	public static void equip(ServerPlayer player, EgoCurioItem item, boolean equipped) {
		var slot = EgoCurioSlots.identifier(item.slot().equals(EgoCurioSlots.BACK) ? EgoCurioSlots.LEFT_BACK : item.slot());
		var inventory = CuriosApi.getCuriosInventory(player).orElseThrow(() -> new IllegalStateException("Missing Curios inventory"));
		if (inventory.getStacksHandler(slot).isEmpty()) inventory.loadDatapacks();
		inventory.getStacksHandler(slot).orElseThrow(() -> new IllegalStateException("Missing Curios slot " + slot))
				.getStacks().setStackInSlot(0, equipped ? new ItemStack(item) : ItemStack.EMPTY);
		NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(player));
	}
}
