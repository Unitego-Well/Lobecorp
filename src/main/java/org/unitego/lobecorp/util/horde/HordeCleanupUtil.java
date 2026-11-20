package org.unitego.lobecorp.util.horde;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.horde.HordeParticipant;

import static net.minecraft.SharedConstants.TICKS_PER_SECOND;

/// 事件尸体的来源与保留期限。
public class HordeCleanupUtil {
	/// 自尸体创建起保留10秒；战斗保护内到期后继续等待。
	public static final int CORPSE_RETENTION_TICKS = 10 * TICKS_PER_SECOND;
	private static final String CORPSE_SOURCE = "lobecorp:horde_corpse_source";

	public static void markDeath(LivingEntity victim, @Nullable Entity killer) {
		boolean eventDeath = victim instanceof Sweeper && HordeParticipant.isEvent(victim)
				|| killer instanceof Sweeper && HordeParticipant.isEvent(killer);
		victim.getPersistentData().putBoolean(CORPSE_SOURCE, eventDeath);
	}

	public static boolean hasTimedCorpse(Entity original) {
		return original instanceof Sweeper && HordeParticipant.isEvent(original)
				|| original.getPersistentData().getBooleanOr(CORPSE_SOURCE, false);
	}

	public static boolean mayClearCorpse(long now, long deadline, boolean protectedByCombat) {
		return !protectedByCombat && deadline >= 0 && now >= deadline;
	}
}
