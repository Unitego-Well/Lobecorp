package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;

import java.util.Map;

public class WorkRetaliation {
	public static void apply(ServerPlayer worker, @Nullable LivingEntity specimen, Map<LcDamageType, Float> damage) {
		var parts = MultiDamageUtil.parts(damage);
		if (parts.isEmpty()) {
			return;
		}

		var source = specimen == null ? new DamageSource(worker.level().registryAccess()
				.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.GENERIC))
				: specimen.damageSources().mobAttack(specimen);
		MultiDamageUtil.dispatch(worker.level(), worker, source, parts);
	}
}
