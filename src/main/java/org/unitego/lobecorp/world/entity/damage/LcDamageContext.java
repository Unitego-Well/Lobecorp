package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.DangerDamagePolicy;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.network.tc.damage.PlayerDamageFilterPayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.LcShieldUtil;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitSpec;

import java.util.EnumSet;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/// 单次命中的运行态；由 DamageContainer 持有，嵌套命中使用各自容器，不持久化。
public class LcDamageContext {
	private static final float SPIRIT_HEALTH_MULTIPLIER = 0.5F;
	private static final float SOUL_HEALTH_MULTIPLIER = 1.5F;
	private static final double SOUL_OVERFLOW_HEALTH_RATIO = 1.0;
	private final Set<LcDamageType> types;
	private final boolean implicitPhysics;
	private float shieldReduction;
	private float physicsDamage;
	private float erosionDamage;
	private float spiritDamage;
	private float soulDamage;
	private float spiritHealthDamage;
	private float soulHealthDamage;
	private float soulOverflowHealthDamage;
	private float soulChange;
	private float healthBeforeSoulHit;
	private double healthRecovery;
	private float pendingHealing;
	private boolean prepared;
	private boolean accepted;
	private int filterChannels;
	private boolean shieldAbsorbed;

	private LcDamageContext(Set<LcDamageType> types, boolean implicitPhysics) {
		this.types = types;
		this.implicitPhysics = implicitPhysics;
	}

	@Nullable
	public static LcDamageContext create(DamageSource source) {
		var types = EnumSet.noneOf(LcDamageType.class);
		for (LcDamageType type : LcDamageType.values()) {
			if (source.is(type.getTag())) {
				types.add(type);
			}
		}

		if (!types.isEmpty()) {
			return new LcDamageContext(types, false);
		}
		return LcDamageType.defaultsToPhysics(source) ? new LcDamageContext(Set.of(LcDamageType.PHYSICS), true) : null;
	}

	private static float finiteDamage(double amount) {
		return (float) Math.min(amount, Float.MAX_VALUE);
	}

	protected static float convertSoulOverflow(float overflow, float maxSoul, float maxHealth) {
		if (!(overflow > 0) || !Float.isFinite(maxSoul) || maxSoul <= 0 || !Float.isFinite(maxHealth) || maxHealth <= 0) {
			return 0;
		}

		return finiteDamage((double) overflow / maxSoul * SOUL_OVERFLOW_HEALTH_RATIO * maxHealth);
	}

	public boolean hasIndependentResources() {
		return types.contains(LcDamageType.SPIRIT) || types.contains(LcDamageType.THE_SOUL);
	}

	public boolean implicitPhysics() {
		return implicitPhysics;
	}

	public boolean hasSoulChannel() {
		return types.contains(LcDamageType.THE_SOUL);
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

	public boolean hasSoulOverflowHealthDamage() {
		return soulOverflowHealthDamage > 0;
	}

	public boolean hasHealthFeedback(LivingEntity entity) {
		return hasHealthDamage() || getResourceHealthDamage() > 0 || hasSoulOverflowHealthDamage()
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
		if (hasSoulChannel()) {
			return LcDamageType.THE_SOUL;
		}
		return types.contains(LcDamageType.EROSION) ? LcDamageType.EROSION
				: types.stream().findFirst().orElse(null);
	}

	public void setPhysicsAfterArmor(float remaining) {
		physicsDamage = remaining;
	}

	public float prepare(LivingEntity entity, DamageSource source, float amount) {
		var resistance = armorResistance(entity);
		float healthAmount = Math.max(0.0F, amount - shieldReduction);
		var weights = source.lobecorp$getChannelWeights();
		if (!weights.isEmpty()) {
			return prepare(entity, source,
					Math.max(0, amount * weights.getOrDefault(LcDamageType.PHYSICS, 0.0F) - shieldReduction),
					Math.max(0, amount * weights.getOrDefault(LcDamageType.EROSION, 0.0F) - shieldReduction),
					amount * weights.getOrDefault(LcDamageType.SPIRIT, 0.0F),
					amount * weights.getOrDefault(LcDamageType.THE_SOUL, 0.0F), resistance);
		}

		return prepare(entity, source, healthAmount, healthAmount, amount, amount, resistance);
	}

	private float prepare(LivingEntity entity, DamageSource source, float physicsAmount, float erosionAmount,
	                      float spiritAmount, float soulAmount, ArmorResistance resistance) {
		float physics = calculate(entity, source, LcDamageType.PHYSICS, physicsAmount, resistance);
		float erosion = calculate(entity, source, LcDamageType.EROSION, erosionAmount, resistance);
		physicsDamage = Math.max(0.0F, physics);
		erosionDamage = Math.max(0.0F, erosion);
		healthRecovery = Math.max(0.0, -(double) physics) + Math.max(0.0, -(double) erosion);
		spiritDamage = calculate(entity, source, LcDamageType.SPIRIT, spiritAmount, resistance);
		soulDamage = calculate(entity, source, LcDamageType.THE_SOUL, soulAmount, resistance);
		if (!entity.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY)) {
			float converted = spiritDamage * SPIRIT_HEALTH_MULTIPLIER;
			spiritHealthDamage = Math.max(0.0F, converted);
			healthRecovery += Math.max(0.0, -(double) converted);
			spiritDamage = 0.0F;
		}

		if (!entity.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL)) {
			soulHealthDamage = finiteDamage(Math.max(0.0, soulDamage) * SOUL_HEALTH_MULTIPLIER);
			soulDamage = 0.0F;
		}

		prepared = true;
		return finiteDamage((double) physicsDamage + erosionDamage + spiritHealthDamage + soulHealthDamage);
	}

	/// 零系数直接免疫；只有负系数能够吸收，防御造成的负结果被截断为零。
	private float calculate(LivingEntity entity, DamageSource source, LcDamageType type, float amount,
	                        ArmorResistance resistance) {
		if (!types.contains(type) || amount <= 0.0F) {
			return 0.0F;
		}

		double coefficient = resistance.coefficient(entity, type) * dangerMultiplier(entity, source, type, resistance);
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

	public static Map<LcDamageType, Double> effectiveResistance(LivingEntity entity) {
		var resistance = armorResistance(entity);
		var coefficients = new EnumMap<LcDamageType, Double>(LcDamageType.class);
		for (var type : LcDamageType.values()) {
			coefficients.put(type, resistance.coefficient(entity, type));
		}
		return coefficients;
	}

	private static ArmorResistance armorResistance(LivingEntity entity) {
		var equipment = EgoArmorSuitUtil.equipped(entity);
		var suppressed = equipment.isPresent() ? EgoArmorSuitUtil.legacyResistanceModifiers(entity) : Set.<Identifier>of();
		var equippedStack = equipment.map(result -> result.stack()).orElse(ItemStack.EMPTY);
		if (equippedStack.getItem() instanceof EgoArmorSuitItem item && item.isActive(entity, equippedStack)) {
			return new ArmorResistance(equippedStack, item.spec(), suppressed);
		}
		return new ArmorResistance(ItemStack.EMPTY, null, suppressed);
	}

	private static class ArmorResistance {
		private final ItemStack activeStack;
		private final @Nullable EgoArmorSuitSpec spec;
		private final Set<Identifier> suppressed;

		private ArmorResistance(ItemStack activeStack, @Nullable EgoArmorSuitSpec spec, Set<Identifier> suppressed) {
			this.activeStack = activeStack;
			this.spec = spec;
			this.suppressed = suppressed;
		}

		private double coefficient(LivingEntity entity, LcDamageType type) {
			var vulnerable = entity.getAttribute(type.getVulnerable());
			double baseline = type.getVulnerable().value().getDefaultValue();
			double suitDelta = spec == null ? 0.0 : spec.multiplier(type) - baseline;
			return vulnerable == null ? baseline + suitDelta : resistance(vulnerable, suitDelta, suppressed);
		}
	}

	private static double resistance(AttributeInstance vulnerable, double suitDelta, Set<Identifier> suppressed) {
		if (suppressed.isEmpty() && suitDelta == 0.0) {
			return vulnerable.getValue();
		}

		var filtered = new AttributeInstance(vulnerable.getAttribute(), instance -> {});
		filtered.setBaseValue(vulnerable.getBaseValue() + suitDelta);
		for (var modifier : vulnerable.getModifiers()) {
			if (!suppressed.contains(modifier.id())) {
				filtered.addTransientModifier(modifier);
			}
		}
		return filtered.getValue();
	}

	private static double dangerMultiplier(LivingEntity entity, DamageSource source, LcDamageType type,
	                                       ArmorResistance resistance) {
		var suit = resistance.spec;
		var attacker = source.getEntity();
		var policy = suit != null && suit.damagePolicy() != DangerDamagePolicy.NEUTRAL ? suit.damagePolicy()
				: entity instanceof DangerDamagePolicy defenderPolicy ? defenderPolicy
				: attacker instanceof DangerDamagePolicy attackerPolicy ? attackerPolicy : DangerDamagePolicy.NEUTRAL;
		if (policy == DangerDamagePolicy.NEUTRAL) {
			return 1.0;
		}

		var equipmentAttack = source.lobecorp$getEquipmentAttack();
		var weapon = equipmentAttack == null ? source.getWeaponItem() : equipmentAttack.stack();
		var attackLevel = weapon == null ? null : DangerLevelUtil.get(weapon).orElse(null);
		if (attackLevel == null && attacker != null) {
			attackLevel = DangerLevelUtil.get(attacker).orElse(null);
		}
		var defenseLevel = DangerLevelUtil.get(resistance.activeStack).or(() -> DangerLevelUtil.get(entity)).orElse(null);
		if (attackLevel == null || defenseLevel == null) {
			return 1.0;
		}

		double multiplier = policy.multiplier(source, entity, type, attackLevel.getLevelValue() - defenseLevel.getLevelValue());
		return Double.isFinite(multiplier) && multiplier >= 0.0 ? multiplier : 1.0;
	}

	/// 普通通道先完成减伤和回血抵消，再加入不接受第二轮减伤的灵魂溢出。
	public float combineHealth(LivingEntity entity, DamageSource source, float damage) {
		if (hasSoulChannel()) {
			healthBeforeSoulHit = entity.getHealth();
		}

		float regular = combineReducedHealth(entity, damage);
		soulOverflowHealthDamage = resolveSoulOverflow(entity, source);
		return finiteDamage((double) regular + soulOverflowHealthDamage);
	}

	public float absorptionEligibleDamage(float damage) {
		return Math.max(0, damage - soulOverflowHealthDamage);
	}

	private float resolveSoulOverflow(LivingEntity entity, DamageSource source) {
		if (soulDamage <= 0) {
			return 0;
		}

		float beforeShield = soulDamage;
		float afterShield = LcShieldUtil.absorb(entity, LcDamageType.THE_SOUL, beforeShield);
		shieldAbsorbed |= afterShield < beforeShield;
		float overflow = applySoulDamage(entity, source, afterShield);
		float healthDamage = convertSoulOverflow(overflow, LcDamageUtil.getMaxTheSoul(entity), entity.getMaxHealth());
		if (afterShield > 0) {
			filterChannels |= 1 << LcDamageType.THE_SOUL.ordinal();
		}

		return healthDamage;
	}

	private float applySoulDamage(LivingEntity entity, DamageSource source, float amount) {
		float before = LcDamageUtil.getTheSoul(entity);
		float overflow = LcDamageUtil.applySoulDamage(entity, source, amount);
		soulChange = LcDamageUtil.getTheSoul(entity) - before;
		return overflow;
	}

	private float combineReducedHealth(LivingEntity entity, float damage) {
		double remaining = (double) damage - healthRecovery;
		pendingHealing = finiteDamage(Math.max(0.0, -remaining));
		accepted = true;
		float positive = finiteDamage(Math.max(0.0, remaining));
		if (implicitPhysics) {
			if (positive > 0.0F) {
				entity.lobecorp$setShieldBlocked(false);
			}
			return positive;
		}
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

		boolean soulHit = hasSoulChannel();
		// 在生命恢复或不死图腾介入前读取实际扣血，包含扣魂时生命上限压低造成的损失。
		float healthLoss = soulHit ? Math.max(0.0F, healthBeforeSoulHit - entity.getHealth()) : 0.0F;
		float healthGain = 0.0F;
		if (pendingHealing > 0.0F) {
			float before = entity.getHealth();
			entity.heal(pendingHealing);
			healthGain = entity.getHealth() - before;
			if (!soulHit || healthGain > 0.0F) {
				DamageParticles.send(entity, source, healthGain, DamageParticlePayload.RECOVERY);
			}
		}

		if (types.contains(LcDamageType.SPIRIT) && entity.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY)) {
			float beforeShield = spiritDamage;
			spiritDamage = LcShieldUtil.absorb(entity, LcDamageType.SPIRIT, spiritDamage);
			shieldAbsorbed |= beforeShield > 0 && spiritDamage < beforeShield;
			LcDamageUtil.applySpiritDamage(entity, source, spiritDamage);
			if (spiritDamage > 0) {
				filterChannels |= 1 << LcDamageType.SPIRIT.ordinal();
			}
		}

		if (soulHit) {
			if (soulDamage <= 0 && entity.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL)) {
				applySoulDamage(entity, source, soulDamage);
			}

			DamageParticles.soulHit(entity, source, healthFeedbackType(), healthLoss, soulChange, healthGain > 0.0F);
		}

		if (!implicitPhysics) {
			entity.lobecorp$setShieldBlocked(shieldAbsorbed && filterChannels == 0);
			PlayerDamageFilterPayload.send(entity, filterChannels);
		}
	}
}
