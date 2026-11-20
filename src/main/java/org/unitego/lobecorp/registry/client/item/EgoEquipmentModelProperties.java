package org.unitego.lobecorp.registry.client.item;

import com.geckolib.constant.dataticket.DataTicket;
import net.minecraft.world.entity.player.Player;

public interface EgoEquipmentModelProperties {
	DataTicket<Player> SOLEMN_SHOOTER = DataTicket.create("lobecorp:solemn_shooter", Player.class);
	public static final DataTicket<Boolean> RED_EYES_HUNTING =
			DataTicket.create("lobecorp:red_eyes_hunting", Boolean.class);

}
