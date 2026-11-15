package org.unitego.lobecorp.events.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.equipment.RedEyesHuntingProperty;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class EgoEquipmentModelEvents {

	@SubscribeEvent
	public static void registerProperties(RegisterConditionalItemModelPropertyEvent event) {
		event.register(Lobecorp.id("red_eyes_hunting"), RedEyesHuntingProperty.CODEC);
	}
}
