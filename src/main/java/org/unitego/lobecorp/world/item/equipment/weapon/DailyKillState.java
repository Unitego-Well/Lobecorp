package org.unitego.lobecorp.world.item.equipment.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/// 保留旧附件的存储字段，日奖励不再与瞄准、动画或装备联动缓存共用状态。
public record DailyKillState(long smileDay, int smileKills) {
	public static final DailyKillState EMPTY = new DailyKillState(-1, 0);
	public static final Codec<DailyKillState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.LONG.optionalFieldOf("smile_day", -1L).forGetter(DailyKillState::smileDay),
			Codec.INT.optionalFieldOf("smile_kills", 0).forGetter(DailyKillState::smileKills)
	).apply(instance, DailyKillState::new));

	public DailyKillState killed(long day) {
		return new DailyKillState(day, day == smileDay ? smileKills + 1 : 1);
	}
}
