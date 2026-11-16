package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.network.tc.damage.PlayerDamageFilterPayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.LcShieldUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;

import java.util.EnumSet;
import java.util.Set;

/// 单次命中的运行态；由 DamageContainer 持有，嵌套命中使用各自容器，不持久化。
public class LcDamageContext {
	private static final float SPIRIT_HEALTH_MULTIPLIER = 0.5F;
	private static final float SOUL_HEALTH_MULTIPLIER = 1.5F;
	private static final double DEPLETED_SOUL_HEALTH_MULTIPLIER = 0.5;
	private final Set<LcDamageType> types;
	private float shieldReduction;
	private float physicsDamage;
	private float erosionDamage;
	private float spiritDamage;
	private float soulDamage;
	private float spiritHealthDamage;
	private float soulHealthDamage;
	private double healthRecovery;
	private float pendingHealing;
	private boolean prepared;
	private boolean accepted;
	private int filterChannels;
	private boolean shieldAbsorbed;

	private LcDamageContext(Set<LcDamageType> types) {
		this.types = types;
	}

	@Nullable
	public static LcDamageContext create(DamageSource source) {
		var types = EnumSet.noneOf(LcDamageType.class);
		for (LcDamageType type : LcDamageType.values()) {
			if (source.is(type.getTag())) {
				types.add(type);
			}
		}

		return types.isEmpty() ? null : new LcDamageContext(types);
	}

	private static float finiteDamage(double amount) {
		return (float) Math.min(amount, Float.MAX_VALUE);
	}

	public boolean hasIndependentResources() {
		return types.contains(LcDamageType.SPIRIT) || types.contains(LcDamageType.THE_SOUL);
	}

	public boolean hasHealthDamage() {
		return types.contains(LcDamageType.PHYSICS) || types.contains(LcDamageType.EROSION);
	}

	public void setShieldReduction(float reduction) {
		shieldReduction = reduction;
	}

	public boolean isPrepared() {
		return prepared;
	}

	public float getPhysicsDamage() {
		return physicsDamage;
	}

	public float getErosionDamage() {
		return erosionDamage;
	}

	public float getResourceHealthDamage() {
		return finiteDamage((double) spiritHealthDamage + soulHealthDamage);
	}

	public boolean hasPendingHealing() {
		return pendingHealing > 0;
	}

	public boolean hasHealthFeedback(LivingEntity entity) {
		return hasHealthDamage() || getResourceHealthDamage() > 0
				|| types.contains(LcDamageType.SPIRIT) && !entity.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY)
				|| types.contains(LcDamageType.THE_SOUL) && !entity.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL);
	}

	public @Nullable LcDamageType healthFeedbackType() {
		if (erosionDamage > 0) {
			return LcDamageType.EROSION;
		}
		if (physicsDamage > 0) {
			return LcDamageType.PHYSICS;
		}
		if (spiritHealthDamage > 0) {
			return LcDamageType.SPIRIT;
		}
		if (soulHealthDamage > 0) {
			return LcDamageType.THE_SOUL;
		}
		return types.contains(LcDamageType.EROSION) ? LcDamageType.EROSION
				: types.stream().findFirst().orElse(null);
	}

	public void setPhysicsAfterArmor(float remaining) {
		physicsDamage = remaining;
	}

	public float prepare(LivingEntity entity, float amount) {
		float healthAmount = Math.max(0.0F, amount - shieldReduction);
		float physics = calculate(entity, LcDamageType.PHYSICS, healthAmount);
		float erosion = calculate(entity, LcDamageType.EROSION, healthAmount);
		physicsDamage = Math.max(0.0F, physics);
		erosionDamage = Math.max(0.0F, erosion);
		healthRecovery = Math.max(0.0, -(double) physics) + Math.max(0.0, -(double) erosion);
		spiritDamage = calculate(entity, LcDamageType.SPIRIT, amount);
		soulDamage = calculate(entity, LcDamageType.THE_SOUL, amount);
		if (!entity.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY)) {
			float converted = spiritDamage * SPIRIT_HEALTH_MULTIPLIER;
			spiritHealthDamage = Math.max(0.0F, converted);
			healthRecovery += Math.max(0.0, -(double) converted);
			spiritDamage = 0.0F;
		}

		if (!entity.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL)) {
			float converted = Math.copySign(finiteDamage(Math.abs((double) soulDamage) * SOUL_HEALTH_MULTIPLIER), soulDamage);
			soulHealthDamage = Math.max(0.0F, converted);
			healthRecovery += Math.max(0.0, -(double) converted);
			soulDamage = 0.0F;
		} else if (soulDamage > 0.0F && ResourceBreakUtil.state(entity).soulBroken()) {
			soulHealthDamage = finiteDamage(soulDamage * DEPLETED_SOUL_HEALTH_MULTIPLIER * entity.getMaxHealth());
			soulDamage = 0.0F;
		}

		prepared = true;
		return finiteDamage((double) physicsDamage + erosionDamage + spiritHealthDamage + soulHealthDamage);
	}

	/// 零系数直接免疫；只有负系数能够吸收，防御造成的负结果被截断为零。
	private float calculate(LivingEntity entity, LcDamageType type, float amount) {
		if (!types.contains(type) || amount <= 0.0F) {
			return 0.0F;
		}

		var vulnerable = entity.getAttribute(type.getVulnerable());
		double coefficient = vulnerable == null ? type.getVulnerable().value().getDefaultValue() : vulnerable.getValue();
		if (coefficient == 0.0) {
			return 0.0F;
		}

		double scaled = amount * coefficient;
		if (coefficient < 0.0) {
			return -finiteDamage(-scaled);
		}

		var defense = entity.getAttribute(type.getDefense());
		double defenseValue = defense == null ? type.getDefense().value().getDefaultValue() : defense.getValue();
		return finiteDamage(Math.max(0.0, scaled - defenseValue));
	}

	/// 在原版护甲、保护、抗性及 Pre 阶段完成后合并回血，不向 DamageContainer 写入负伤害。
	public float combineHealth(LivingEntity entity, float damage) {
		double remaining = (double) damage - healthRecovery;
		pendingHealing = finiteDamage(Math.max(0.0, -remaining));
		accepted = true;
		float positive = finiteDamage(Math.max(0.0, remaining));
		double total = (double) physicsDamage + erosionDamage + spiritHealthDamage + soulHealthDamage;
		if (positive <= 0 || total <= 0) {
			return positive;
		}

		// 共同减伤与 Pre 处理后按护甲后的通道权重分摊，回血先抵消，不消耗护盾。
		float physics = finiteDamage(positive * (physicsDamage / total));
		float spirit = finiteDamage(positive * (spiritHealthDamage / total));
		float soul = finiteDamage(positive * (soulHealthDamage / total));
		float erosion = spiritHealthDamage == 0.0F && soulHealthDamage == 0.0F
				? positive - physics : finiteDamage(positive * (erosionDamage / total));
		float beforeShield = finiteDamage((double) physics + erosion + spirit + soul);
		physics = LcShieldUtil.absorb(entity, LcDamageType.PHYSICS, physics);
		erosion = LcShieldUtil.absorb(entity, LcDamageType.EROSION, erosion);
		spirit = LcShieldUtil.absorb(entity, LcDamageType.SPIRIT, spirit);
		soul = LcShieldUtil.absorb(entity, LcDamageType.THE_SOUL, soul);
		float remainingDamage = finiteDamage((double) physics + erosion + spirit + soul);
		shieldAbsorbed |= remainingDamage < beforeShield;
		if (physics > 0) {
			filterChannels |= 1 << LcDamageType.PHYSICS.ordinal();
		}

		if (erosion > 0) {
			filterChannels |= 1 << LcDamageType.EROSION.ordinal();
		}

		if (spirit > 0) {
			filterChannels |= 1 << LcDamageType.SPIRIT.ordinal();
		}

		if (soul > 0) {
			filterChannels |= 1 << LcDamageType.THE_SOUL.ordinal();
		}

		return remainingDamage;
	}

	public void finish(LivingEntity entity, DamageSource source) {
		prepared = false;
		if (!accepted) {
			return;
		}

		if (pendingHealing > 0.0F) {
			float before = entity.getHealth();
			entity.heal(pendingHealing);
			DamageParticles.send(entity, source, entity.getHealth() - before, DamageParticlePayload.RECOVERY);
		}

		if (types.contains(LcDamageType.SPIRIT) && entity.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY)) {
			float beforeShield = spiritDamage;
			spiritDamage = LcShieldUtil.absorb(entity, LcDamageType.SPIRIT, spiritDamage);
			shieldAbsorbed |= beforeShield > 0 && spiritDamage < beforeShield;
			LcDamageUtil.applyResourceDamage(entity, LcDamageType.SPIRIT, spiritDamage, source);
			if (spiritDamage > 0) {
				filterChannels |= 1 << LcDamageType.SPIRIT.ordinal();
			}
		}

		if (types.contains(LcDamageType.THE_SOUL) && entity.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL)
				&& soulHealthDamage == 0) {
			float beforeShield = soulDamage;
			soulDamage = LcShieldUtil.absorb(entity, LcDamageType.THE_SOUL, soulDamage);
			shieldAbsorbed |= beforeShield > 0 && soulDamage < beforeShield;
			LcDamageUtil.applyResourceDamage(entity, LcDamageType.THE_SOUL, soulDamage, source);
			if (soulDamage > 0) {
				filterChannels |= 1 << LcDamageType.THE_SOUL.ordinal();
			}
		}

		entity.lobecorp$setShieldBlocked(shieldAbsorbed && filterChannels == 0);
		PlayerDamageFilterPayload.send(entity, filterChannels);
	}
}
