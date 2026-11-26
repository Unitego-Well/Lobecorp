package org.unitego.lobecorp.util.horde;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.horde.Hordes;
import org.unitego.lobecorp.registry.world.horde.HordeProfiles;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeSavedData;

import static net.minecraft.SharedConstants.TICKS_PER_SECOND;

/// 事件尸体的来源与保留期限。
public class HordeCleanupUtil {
	/// 自尸体创建起保留10秒；战斗保护内到期后继续等待。
	public static final int CORPSE_RETENTION_TICKS = 10 * TICKS_PER_SECOND;
	private static final String CORPSE_SOURCE = "lobecorp:horde_corpse_source";

	public static void markDeath(LivingEntity victim, @Nullable Entity killer) {
		boolean eventDeath = isTimedCorpseOwner(victim) || isTimedCorpseOwner(killer);
		victim.getPersistentData().putBoolean(CORPSE_SOURCE, eventDeath);
	}

	public static boolean hasTimedCorpse(Entity original) {
		return isTimedCorpseOwner(original)
				|| original.getPersistentData().getBooleanOr(CORPSE_SOURCE, false);
	}

	public static boolean mayClearCorpse(long now, long deadline, boolean protectedByCombat) {
		return !protectedByCombat && deadline >= 0 && now >= deadline;
	}

	private static boolean isTimedCorpseOwner(@Nullable Entity entity) {
		if (entity == null || !HordeParticipant.isEvent(entity)) {
			return false;
		}
		if (entity.level() instanceof ServerLevel level) {
			var ownerEvent = HordeSavedData.get(level.getServer()).events().get(HordeParticipant.get(entity).eventUuid());
			if (ownerEvent != null) {
				var profile = Hordes.profile(ownerEvent.profile());
				return profile != null && profile.ownsTimedCorpse(entity);
			}
		}
		for (var profile : HordeProfiles.values()) {
			if (profile.ownsTimedCorpse(entity)) {
				return true;
			}
		}
		return false;
	}
}
