package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.DangerDamagePolicy;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.network.tc.damage.PlayerDamageFilterPayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.LcShieldUtil;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitSpec;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/// 单次命中的运行态；由 DamageContainer 持有，嵌套命中使用各自容器，不持久化。
public class LcDamageContext {
	private static final float SPIRIT_HEALTH_MULTIPLIER = 0.5F;
	private static final float SOUL_HEALTH_MULTIPLIER = 1.5F;
	private static final double SOUL_OVERFLOW_HEALTH_RATIO = 1.0;
	private final LcDamageType color;
	private final boolean implicitPhysics;
	private final boolean untypedShield;
	private boolean resourceOnly;
	private boolean recoveringResource;
	private float resourceAmount;
	private @Nullable ServerLevel soulLevel;
	private @Nullable LivingResourceChangeEvent soulEvent;
	private float healthLoss;
	private double healthRecovery;
	private float pendingHealing;
	private boolean prepared;
	private boolean accepted;

	private LcDamageContext(LcDamageType color, boolean implicitPhysics, boolean untypedShield) {
		this.color = color;
		this.implicitPhysics = implicitPhysics;
		this.untypedShield = untypedShield;
	}

	@Nullable
	public static LcDamageContext create(DamageSource source) {
		if (source.is(LcDamageTypes.SOUL_COMPENSATION)) {
			return new LcDamageContext(LcDamageType.THE_SOUL, false, false);
		}

		var color = LcDamageType.resolveExplicit(source);
		if (color != null) {
			return new LcDamageContext(color, false, source.is(LcDamageTypeTags.UNTYPED_SHIELD));
		}
		return LcDamageType.defaultsToPhysics(source) ? new LcDamageContext(LcDamageType.PHYSICS, true, true) : null;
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

	public LcDamageType color() {
		return color;
	}

	public boolean resourceOnly() {
		return resourceOnly;
	}

	public boolean bypassesItemShield() {
		return color == LcDamageType.SPIRIT || color == LcDamageType.THE_SOUL;
	}

	public boolean implicitPhysics() {
		return implicitPhysics;
	}

	public boolean isPrepared() {
		return prepared;
	}

	public boolean hasPendingHealing() {
		return pendingHealing > 0;
	}

	public float prepare(LivingEntity entity, DamageSource source, float amount) {
		float adjusted = calculate(entity, source, color, amount, armorResistance(entity));
		resourceOnly = switch (color) {
			case SPIRIT -> entity.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY);
			case THE_SOUL -> entity.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL);
			default -> false;
		};
		prepared = true;
		if (resourceOnly) {
			recoveringResource = adjusted < 0;
			resourceAmount = adjusted;
			return Math.max(0, adjusted);
		}

		adjusted = switch (color) {
			case SPIRIT -> adjusted * SPIRIT_HEALTH_MULTIPLIER;
			case THE_SOUL -> finiteDamage(Math.max(0.0, adjusted) * SOUL_HEALTH_MULTIPLIER);
			default -> adjusted;
		};
		healthRecovery = Math.max(0.0, -(double) adjusted);
		return Math.max(0, adjusted);
	}

	/// 零系数直接免疫；只有负系数能够吸收，防御造成的负结果被截断为零。
	private float calculate(LivingEntity entity, DamageSource source, LcDamageType type, float amount,
	                        ArmorResistance resistance) {
		if (amount <= 0.0F) {
			return 0.0F;
		}

		double coefficient = resistance.coefficient(entity, type) * dangerMultiplier(entity, source, type, resistance);
		var bridge = ModContributions.active();
		if (bridge != null) {
			var fixed = entity.getAttribute(type.getDefense());
			return bridge.mitigate(amount, coefficient, fixed == null ? type.getDefense().value().getDefaultValue() : fixed.getValue());
		}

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
		var equippedStack = equipment.map(result -> result.stack()).orElse(ItemStack.EMPTY);
		if (equippedStack.getItem() instanceof EgoArmorSuitItem item && item.isActive(entity, equippedStack)) {
			return new ArmorResistance(equippedStack, item.spec(), EgoArmorSuitUtil.legacyResistanceModifiers(entity));
		}
		return new ArmorResistance(ItemStack.EMPTY, null, Set.of());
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

	public float combineHealth(LivingEntity entity, float damage) {
		accepted = true;
		double afterRecovery = (double) damage - healthRecovery;
		pendingHealing = finiteDamage(Math.max(0.0, -afterRecovery));
		float positive = finiteDamage(Math.max(0.0, afterRecovery));
		float remaining = untypedShield ? LcShieldUtil.absorbUntyped(entity, positive)
				: LcShieldUtil.absorb(entity, color, positive);
		if (!untypedShield) {
			entity.lobecorp$setShieldBlocked(positive > 0 && remaining <= 0);
		}
		if (!resourceOnly) {
			return remaining;
		}

		if (!recoveringResource || positive > 0) {
			resourceAmount = remaining;
			recoveringResource = false;
		}
		if (color == LcDamageType.THE_SOUL && entity.level() instanceof ServerLevel level) {
			soulLevel = level;
		}
		return 0;
	}

	public void setSoulEvent(@Nullable LivingResourceChangeEvent event) {
		soulEvent = event;
	}

	public boolean ownsSoulEvent(LivingResourceChangeEvent event) {
		return soulEvent == event;
	}

	public void addHealthLoss(float before, float after) {
		healthLoss = finiteDamage((double) healthLoss + Math.max(0, before - after));
	}

	public float healthLoss() {
		return healthLoss;
	}

	public void settleSoul(LivingEntity entity, DamageSource source) {
		var level = soulLevel;
		soulLevel = null;
		if (level == null) {
			return;
		}

		float pendingAmount = resourceAmount;
		resourceAmount = 0;
		if (!entity.isAlive() || entity.isRemoved() || entity.level() != level) {
			return;
		}

		var result = LcDamageUtil.applySoulDamage(entity, source, pendingAmount, this);
		float compensation = convertSoulOverflow(result.overflow(), LcDamageUtil.getMaxTheSoul(entity), entity.getMaxHealth());
		boolean paysCompensation = compensation > 0 && entity.isAlive() && !entity.isRemoved() && entity.level() == level;
		DamageParticles.soulHit(entity, source, healthLoss, result.change(),
				!recoveringResource && result.requested() >= 0 && !paysCompensation);
		if (result.consumed() || healthLoss > 0) {
			PlayerDamageFilterPayload.send(entity, color);
		}
		if (paysCompensation) {
			LcDamageUtil.applySoulCompensation(level, entity, source, compensation);
		}
	}

	public void finish(LivingEntity entity, DamageSource source) {
		prepared = false;
		if (!accepted) {
			return;
		}

		if (pendingHealing > 0.0F) {
			float before = entity.getHealth();
			entity.heal(pendingHealing);
			float healthGain = entity.getHealth() - before;
			if (healthGain > 0.0F) {
				DamageParticles.send(entity, source, healthGain, DamageParticlePayload.RECOVERY);
			}
		}

		if (resourceOnly && color == LcDamageType.SPIRIT) {
			var result = LcDamageUtil.applySpiritDamage(entity, source, resourceAmount);
			if (result.consumed()) {
				PlayerDamageFilterPayload.send(entity, color);
			}
		}
	}
}
