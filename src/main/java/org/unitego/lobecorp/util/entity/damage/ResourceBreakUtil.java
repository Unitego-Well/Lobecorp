package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.Tags;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.PanicTypes;
import org.unitego.lobecorp.registry.world.entity.SoulTypes;
import org.unitego.lobecorp.registry.world.tag.LcEntityTypeTags;
import org.unitego.lobecorp.world.entity.damage.ResourceBreakState;

import java.util.Optional;

public class ResourceBreakUtil {
	private static final Identifier SOUL_HEALTH_PENALTY = Lobecorp.id("soul_fracture_health");
	private static final int WEAKNESS_REFRESH_TICKS = 2;

	public static ResourceBreakState state(LivingEntity entity) {
		var state = entity.getExistingDataOrNull(LcAttachmentTypes.RESOURCE_BREAK);
		return state == null ? ResourceBreakState.EMPTY : state;
	}

	public static boolean preventsCombat(LivingEntity entity) {
		return state(entity).panicType().map(LcRegistries.PANIC_TYPE::getValue)
				.map(type -> type.preventsCombat(entity)).orElse(false);
	}

	public static float outgoingMultiplier(LivingEntity entity) {
		return state(entity).panicType().map(LcRegistries.PANIC_TYPE::getValue)
				.map(type -> type.outgoingMultiplier(entity)).orElse(1.0F);
	}

	public static void initializeDefaults(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		var old = state(entity);
		boolean boss = entity.is(Tags.EntityTypes.BOSSES) || entity.is(LcEntityTypeTags.BOSS);
		var panic = boss ? PanicTypes.AGITATED.getId()
				: entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER
				? PanicTypes.ATROPHIED.getId() : PanicTypes.PANIC.getId();
		var soul = boss ? SoulTypes.FRACTURED_ECHO.getId() : SoulTypes.FINAL_CURTAIN.getId();
		var previousPanic = old.panicType().filter(id -> !id.getNamespace().equals(Lobecorp.NAMESPACE)
				|| LcRegistries.PANIC_TYPE.getValue(id) != null);
		var next = new ResourceBreakState(previousPanic.isPresent() ? previousPanic : Optional.of(panic),
				old.soulType().isPresent() ? old.soulType() : Optional.of(soul), old.panicBroken(), old.soulBroken(),
				old.soulHealthPenaltyRatio());
		if (!next.equals(old)) {
			entity.setData(LcAttachmentTypes.RESOURCE_BREAK, next);
		}
	}

	public static void setType(LivingEntity entity, Identifier id, boolean panic) {
		if (entity.level().isClientSide()) {
			return;
		}

		var old = state(entity);
		var previous = panic ? old.panicType() : old.soulType();
		boolean broken = panic ? old.panicBroken() : old.soulBroken() || old.soulHealthPenaltyRatio() > 0;
		if (previous.filter(id::equals).isPresent()) {
			return;
		}

		if (broken && previous.isPresent()) {
			return;
		}

		var next = new ResourceBreakState(panic ? Optional.of(id) : old.panicType(),
				panic ? old.soulType() : Optional.of(id), old.panicBroken(), old.soulBroken(), old.soulHealthPenaltyRatio());
		entity.setData(LcAttachmentTypes.RESOURCE_BREAK, next);
		if (panic && broken) {
			var type = LcRegistries.PANIC_TYPE.getValue(id);
			if (type != null) {
				type.onDepleted(entity);
			}
		}

		tick(entity);
	}

	public static void changed(LivingResourceChangeEvent event) {
		update(event.getEntity(), false);
		if (event.getDamageType() == LcDamageType.SPIRIT && event.getEntity().isAlive()) {
			state(event.getEntity()).panicType().map(LcRegistries.PANIC_TYPE::getValue)
					.ifPresent(type -> type.onRationalityChanged(event.getEntity()));
		}
	}

	public static void tick(LivingEntity entity) {
		update(entity, true);
	}

	private static void update(LivingEntity entity, boolean advance) {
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
		var soulType = old.soulType().map(LcRegistries.SOUL_TYPE::getValue).orElse(null);
		double penalty = soulType == null ? 0
				: soulType.healthPenaltyRatio(resources.theSoul(), resources.maxTheSoul());
		var next = new ResourceBreakState(old.panicType(), old.soulType(), panic, soul, penalty);
		if (!next.equals(old)) {
			entity.setData(LcAttachmentTypes.RESOURCE_BREAK, next);
		}

		var panicType = next.panicType().map(LcRegistries.PANIC_TYPE::getValue).orElse(null);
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

		applySoul(entity, next);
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

		return wasBroken || maximum > 0 && current <= -maximum;
	}

	private static void applySoul(LivingEntity entity, ResourceBreakState state) {
		var health = entity.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			var modifier = health.getModifier(SOUL_HEALTH_PENALTY);
			if (state.soulHealthPenaltyRatio() <= 0) {
				if (modifier != null) {
					health.removeModifier(SOUL_HEALTH_PENALTY);
				}
			} else if (modifier == null || modifier.amount() != -state.soulHealthPenaltyRatio()
					|| modifier.operation() != AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
				health.removeModifier(SOUL_HEALTH_PENALTY);
				health.addTransientModifier(new AttributeModifier(SOUL_HEALTH_PENALTY, -state.soulHealthPenaltyRatio(),
						AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
				entity.setHealth(Math.min(entity.getHealth(), entity.getMaxHealth()));
			}
		}

		var type = state.soulType().map(LcRegistries.SOUL_TYPE::getValue).orElse(null);
		if (state.soulBroken() && type != null && type.weaknessAmplifier() >= 0) {
			entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_REFRESH_TICKS,
					type.weaknessAmplifier(), false, false, true));
		}
	}
}
