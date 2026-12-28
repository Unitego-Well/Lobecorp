package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.seedoflight.api.combat.CombatShields;
import org.unitego.seedoflight.api.containment.WorkRisk.Channel;

/// 服务端拥有护盾结算；效果负责期限，附件负责剩余量及授予时容量。
public class LcShieldUtil {
	public static Holder<MobEffect> effect(LcDamageType type) {
		return CombatShields.effect(Channel.valueOf(type.name()));
	}

	public static float remaining(LivingEntity entity, LcDamageType type) {
		return CombatShields.remaining(entity, Channel.valueOf(type.name()));
	}

	public static float capacity(LivingEntity entity, LcDamageType type) {
		return CombatShields.capacity(entity, Channel.valueOf(type.name()));
	}

	public static float absorb(LivingEntity entity, LcDamageType type, float damage) {
		if (entity.level().isClientSide() || damage <= 0) return damage;

		float available = remaining(entity, type);
		if (available <= 0) return damage;

		var container = entity.lobecorp$getDamageContainer();
		float overflow = CombatShields.absorb(entity, Channel.valueOf(type.name()), damage);
		if (container != null) {
			DamageParticles.send(entity, container.getSource(), Math.min(damage, available), DamageParticlePayload.SHIELD, type);
		}
		return overflow;
	}

	/// 沿用旧项目：没有四色标记的普通伤害依次经过当前持有的护盾。
	public static float absorbUntyped(LivingEntity entity, float damage) {
		float incoming = damage;
		for (var type : LcDamageType.values()) {
			damage = absorb(entity, type, damage);
		}

		entity.lobecorp$setShieldBlocked(incoming > 0 && damage <= 0);
		return damage;
	}
}
