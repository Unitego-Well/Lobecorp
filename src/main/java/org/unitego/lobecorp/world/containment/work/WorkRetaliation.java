package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;

import java.util.EnumMap;
import java.util.Map;

public class WorkRetaliation {
	public static void apply(ServerPlayer worker, @Nullable LivingEntity specimen, Map<LcDamageType, Float> damage) {
		float carrier = 0;
		for (float amount : damage.values()) {
			if (Float.isFinite(amount) && amount > carrier) {
				carrier = amount;
			}
		}
		if (carrier <= 0) {
			return;
		}

		var source = specimen == null ? new DamageSource(worker.level().registryAccess()
				.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.GENERIC))
				: specimen.damageSources().mobAttack(specimen);
		var weights = new EnumMap<LcDamageType, Float>(LcDamageType.class);
		for (var type : LcDamageType.values()) {
			source.lobecorp$removeLcDamageType(type);
			float amount = damage.getOrDefault(type, 0f);
			if (Float.isFinite(amount) && amount > 0) {
				weights.put(type, amount / carrier);
				source.lobecorp$addLcDamageType(type);
			}
		}
		source.lobecorp$setChannelWeights(weights);
		worker.hurtServer(worker.level(), source, carrier);
	}
}
