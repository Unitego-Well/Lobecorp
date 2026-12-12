package org.unitego.lobecorp.events;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentSynergyUtil;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class EgoEquipmentEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onCurioModifiers(CurioAttributeModifierEvent event) {
		EgoArmorSuitItem.deferNativeModifiers(event);
	}

	@SubscribeEvent
	public static void changed(LivingEquipmentChangeEvent event) {
		if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
			ItemOperations.refreshSources(player);
		}
		if (event.getEntity().hasData(LcAttachmentTypes.EGO_SYNERGY) || event.getFrom().getItem() instanceof IEgoWeapon
				|| event.getTo().getItem() instanceof IEgoWeapon || event.getFrom().getItem() instanceof EgoArmorItem
				|| event.getTo().getItem() instanceof EgoArmorItem) {
			EgoEquipmentSynergyUtil.markDirty(event.getEntity());
		}
	}
}
