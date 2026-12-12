package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.resources.Identifier;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.PanicTypes;
import org.unitego.lobecorp.registry.world.entity.SoulTypes;
import org.unitego.lobecorp.util.entity.EntityUtil;
import org.unitego.lobecorp.world.entity.damage.ResourceBreakState;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;
import org.unitego.lobecorp.world.entity.damage.PanicType;
import org.unitego.lobecorp.world.entity.damage.SoulType;

import java.util.Optional;

public class ResourceBreakUtil {
	private static final Identifier SOUL_HEALTH_PENALTY = Lobecorp.id("soul_fracture_health");
	private static final Identifier SOUL_DAMAGE_VULNERABILITY = Lobecorp.id("soul_fracture_damage_taken");
	private static final int WEAKNESS_REFRESH_TICKS = 2;

	public static ResourceBreakState state(LivingEntity entity) {
		var state = entity.getExistingDataOrNull(LcAttachmentTypes.RESOURCE_BREAK);
		return state == null ? ResourceBreakState.EMPTY : state;
	}

	public static boolean preventsCombat(LivingEntity entity) {
		return state(entity).panicType().filter(Holder::isBound).map(Holder::value)
				.map(type -> type.preventsCombat(entity)).orElse(false);
	}

	public static float outgoingMultiplier(LivingEntity entity) {
		return state(entity).panicType().filter(Holder::isBound).map(Holder::value)
				.map(type -> type.outgoingMultiplier(entity)).orElse(1.0F);
	}

	public static void initializeDefaults(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		var old = state(entity);
		boolean boss = EntityUtil.isBoss(entity);
		Holder<PanicType> panic = boss ? PanicTypes.AGITATED
				: entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER
				? PanicTypes.ATROPHIED : PanicTypes.PANIC;
		Holder<SoulType> soul = boss ? SoulTypes.FRACTURED_ECHO : SoulTypes.FINAL_CURTAIN;
		var previousPanic = old.panicType().filter(holder -> holder.isBound()
				|| holder.unwrapKey().filter(key -> !key.identifier().getNamespace().equals(Lobecorp.NAMESPACE)).isPresent());
		var next = new ResourceBreakState(previousPanic.isPresent() ? previousPanic : Optional.of(panic),
				old.soulType().isPresent() ? old.soulType() : Optional.of(soul), old.panicBroken(), old.soulBroken(),
				old.soulHealthPenaltyRatio());
		if (!next.equals(old)) {
			entity.setData(LcAttachmentTypes.RESOURCE_BREAK, next);
		}
	}

	public static void setPanicType(LivingEntity entity, Holder<PanicType> type) {
		setType(entity, Optional.of(type), Optional.empty(), true);
	}

	public static void setSoulType(LivingEntity entity, Holder<SoulType> type) {
		setType(entity, Optional.empty(), Optional.of(type), false);
	}

	private static void setType(LivingEntity entity, Optional<Holder<PanicType>> panicType,
	                            Optional<Holder<SoulType>> soulType, boolean panic) {
		if (entity.level().isClientSide()) {
			return;
		}

		var old = state(entity);
		var previous = panic ? old.panicType() : old.soulType();
		boolean broken = panic ? old.panicBroken() : old.soulBroken() || old.soulHealthPenaltyRatio() > 0;
		if (panic ? old.panicType().equals(panicType) : old.soulType().equals(soulType)) {
			return;
		}

		if (broken && previous.isPresent()) {
			return;
		}

		var next = new ResourceBreakState(panic ? panicType : old.panicType(),
				panic ? old.soulType() : soulType, old.panicBroken(), old.soulBroken(), old.soulHealthPenaltyRatio());
		entity.setData(LcAttachmentTypes.RESOURCE_BREAK, next);
		if (panic && broken) {
			var type = panicType.filter(Holder::isBound).map(Holder::value).orElse(null);
			if (type != null) {
				type.onDepleted(entity);
			}
		}

		tick(entity);
	}

	public static void changed(LivingResourceChangeEvent event) {
		var entity = event.getEntity();
		var context = LcDamageUtil.context(entity.lobecorp$getDamageContainer());
		update(entity, false, context != null && context.ownsSoulEvent(event) ? context : null);
		if (event.getDamageType() == LcDamageType.SPIRIT && event.getEntity().isAlive()) {
			state(event.getEntity()).panicType().filter(Holder::isBound).map(Holder::value)
					.ifPresent(type -> type.onRationalityChanged(event.getEntity()));
		}
	}

	public static void tick(LivingEntity entity) {
		update(entity, true, null);
	}

	private static void update(LivingEntity entity, boolean advance, @Nullable LcDamageContext context) {
		if (entity.level().isClientSide() || !entity.isAlive()) {
			return;
		}

		var resources = entity.getExistingDataOrNull(LcAttachmentTypes.LC_RESOURCES);
		if (resources == null) {
			return;
		}

		var old = state(entity);
		boolean panic = panicBroken(old.panicBroken(), resources.rationality(), resources.maxRationality());
		boolean soul = broken(old.soulBroken(), resources.theSoul(), resources.maxTheSoul());
		var soulType = old.soulType().filter(Holder::isBound).map(Holder::value).orElse(null);
		double penalty = soulType == null ? 0
				: soulType.healthPenaltyRatio(resources.theSoul(), resources.maxTheSoul());
		var next = new ResourceBreakState(old.panicType(), old.soulType(), panic, soul, penalty);
		if (!next.equals(old)) {
			entity.setData(LcAttachmentTypes.RESOURCE_BREAK, next);
		}

		var panicType = next.panicType().filter(Holder::isBound).map(Holder::value).orElse(null);
		if (panicType != null) {
			if (panic && !old.panicBroken()) {
				panicType.onDepleted(entity);
			} else if (!panic && old.panicBroken()) {
				panicType.onRecovered(entity);
			}

			if (advance) {
				panicType.tick(entity);
			}
		}

		if (soul != old.soulBroken()) {
			ResourceRecoveryUtil.soulDepletionChanged(entity, soul);
		}

		applySoul(entity, next, context);
	}

	private static boolean broken(boolean wasBroken, float current, float maximum) {
		if (maximum > 0 && current >= maximum) {
			return false;
		}

		return wasBroken || maximum > 0 && current <= 0;
	}

	private static boolean panicBroken(boolean wasBroken, float current, float maximum) {
		if (current >= 0) {
			return false;
		}

		return wasBroken || willTriggerPanic(false, current, maximum);
	}

	public static boolean willTriggerPanic(boolean wasBroken, float resultingRationality, float maximum) {
		return !wasBroken && maximum > 0 && resultingRationality <= -maximum;
	}

	private static void applySoul(LivingEntity entity, ResourceBreakState state, @Nullable LcDamageContext context) {
		double healthPenalty = state.soulHealthPenaltyRatio();
		if (updateMultiplier(entity.getAttribute(Attributes.MAX_HEALTH), SOUL_HEALTH_PENALTY, -healthPenalty)
				&& healthPenalty > 0) {
			float before = entity.getHealth();
			entity.setHealth(Math.min(before, entity.getMaxHealth()));
			if (context != null) {
				context.addHealthLoss(before, entity.getHealth());
			}
		}

		var type = state.soulType().filter(Holder::isBound).map(Holder::value).orElse(null);
		double damageBonus = state.soulBroken() && type != null ? type.depletedDamageBonus() : 0.0;
		updateMultiplier(entity.getAttribute(LcAttributes.DAMAGE_TAKEN_MULTIPLIER), SOUL_DAMAGE_VULNERABILITY, damageBonus);
		if (state.soulBroken() && type != null && type.weaknessAmplifier() >= 0) {
			entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_REFRESH_TICKS,
					type.weaknessAmplifier(), false, false, true));
		}
	}

	private static boolean updateMultiplier(@Nullable AttributeInstance attribute, Identifier id, double amount) {
		if (attribute == null) {
			return false;
		}

		if (amount == 0.0) {
			return attribute.removeModifier(id);
		}

		var previous = attribute.getModifier(id);
		var operation = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
		if (previous != null && previous.amount() == amount && previous.operation() == operation) {
			return false;
		}

		attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
		return true;
	}
}
