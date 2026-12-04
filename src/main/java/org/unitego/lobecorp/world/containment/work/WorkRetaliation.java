package org.unitego.lobecorp.world.containment.work;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.world.containment.PortraitBond;

import java.util.Map;
import java.util.UUID;

public class WorkRetaliation {
	public static void apply(LivingEntity worker, @Nullable LivingEntity specimen, Map<LcDamageType, Float> damage) {
		apply(worker, specimen, damage, null);
	}

	static void apply(LivingEntity worker, @Nullable LivingEntity specimen, Map<LcDamageType, Float> damage, @Nullable UUID facility) {
		var parts = MultiDamageUtil.parts(damage);
		if (parts.isEmpty() || !(worker.level() instanceof ServerLevel level)) {
			return;
		}

		var family = specimen == null ? LcDamageTypes.UNOWNED_WORK_RETALIATION : LcDamageTypes.WORK_RETALIATION;
		var recipient = facility == null ? worker : PortraitBond.consume(worker, level, facility);
		MultiDamageUtil.dispatchRegistered(level, recipient,
				color -> LcDamageTypes.source(level, family.key(color), specimen, specimen), parts, false);
	}
}
