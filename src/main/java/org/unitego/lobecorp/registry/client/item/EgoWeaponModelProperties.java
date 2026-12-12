package org.unitego.lobecorp.registry.client.item;

import com.geckolib.constant.dataticket.DataTicket;
import net.minecraft.world.entity.player.Player;

public interface EgoWeaponModelProperties {
	DataTicket<Player> SOLEMN_SHOOTER = DataTicket.create("lobecorp:solemn_shooter", Player.class);
}
