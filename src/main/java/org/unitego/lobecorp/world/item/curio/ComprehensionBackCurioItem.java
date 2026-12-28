package org.unitego.lobecorp.world.item.curio;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;
import org.unitego.lobecorp.world.item.component.curio.ICurioComponent;
import org.unitego.egocurios.GiftItems;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;

public class ComprehensionBackCurioItem extends EgoCurioItem {
	public ComprehensionBackCurioItem(Properties properties, GiftItems.Definition definition,
	                                    List<ICurioComponent> components) {
		super(properties, definition, components);
	}

	@Override
	protected void attack(ServerPlayer player) {
		ComprehensionBack.onAttackInput(player);
	}

	@Override
	public void curioTick(SlotContext context, ItemStack stack) {
		super.curioTick(context, stack);
		var entity = context.entity();
		if (!(entity.level() instanceof ServerLevel) || !entity.isAlive()) {
			return;
		}

		var back = ComprehensionBack.find(context);
		if (back == null) {
			back = VirtualEntities.add(new ComprehensionBack(context));
		}
		back.touch();
	}

	@Override
	public void onUnequip(SlotContext context, ItemStack next, ItemStack stack) {
		super.onUnequip(context, next, stack);
		if (!context.entity().level().isClientSide()) {
			var back = ComprehensionBack.find(context);
			if (back != null) {
				back.remove();
			}
		}
	}
}
