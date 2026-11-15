package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.api.LcDamageType;

import java.util.List;

/// 暂保留现有迁移的玩家恢复映射；员工范围及灵魂通道映射另有待确认标记。
public record PlayerChannelRecoveryComponent() implements IWeaponComponent {
	public boolean recover(LivingEntity target, List<LcDamageType> channels, float amount) {
		if (!(target instanceof Player) || channels.size() != 1) {
			return false;
		}
		switch (channels.getFirst()) {
			case PHYSICS, EROSION -> target.heal(amount);
			case SPIRIT -> target.lobecorp$healRationality(amount);
			case THE_SOUL -> target.lobecorp$healTheSoul(amount);
		}
		return true;
	}
}
