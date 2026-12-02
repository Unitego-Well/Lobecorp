package org.unitego.lobecorp.util.entity.damage;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.ILcDamageContainer;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;
import org.unitego.lobecorp.world.entity.damage.LcResourceState;

import java.util.function.BooleanSupplier;

public class LcDamageUtil {
	/// 调用方只捕获紧邻伤害调用的结果，返回后立即恢复目标的运行态。
	public static boolean captureShieldBlock(Entity target, BooleanSupplier hurt, LocalBooleanRef blocked) {
		blocked.set(false);
		if (!(target instanceof LivingEntity living)) {
			return hurt.getAsBoolean();
		}

		boolean previousCapture = living.lobecorp$isCapturingShieldBlock();
		boolean previousBlocked = living.lobecorp$isShieldBlocked();
		living.lobecorp$setCapturingShieldBlock(true);
		try {
			boolean result = hurt.getAsBoolean();
			blocked.set(result && living.lobecorp$isShieldBlocked());
			return result;
		} finally {
			living.lobecorp$setCapturingShieldBlock(previousCapture);
			living.lobecorp$setShieldBlocked(previousBlocked);
		}
	}

	public static LcResourceState fullResources(IAttachmentHolder holder) {
		if (holder instanceof LivingEntity entity) {
			float rationality = getMaxRationality(entity);
			float soul = getMaxTheSoul(entity);
			return new LcResourceState(rationality, soul, rationality, soul);
		}

		return new LcResourceState(0.0F, 0.0F, 0.0F, 0.0F);
	}

	public static float getMaxRationality(LivingEntity entity) {
		var attribute = entity.getAttribute(LcAttributes.MAX_RATIONALITY);
		return attribute == null ? 0.0F : (float) attribute.getValue();
	}

	public static float getMaxTheSoul(LivingEntity entity) {
		var attribute = entity.getAttribute(LcAttributes.MAX_THE_SOUL);
		return attribute == null ? 0.0F : (float) attribute.getValue();
	}

	public static float getRationality(LivingEntity entity) {
		refreshResources(entity);
		return entity.getData(LcAttachmentTypes.LC_RESOURCES).rationality();
	}

	public static float getTheSoul(LivingEntity entity) {
		refreshResources(entity);
		return entity.getData(LcAttachmentTypes.LC_RESOURCES).theSoul();
	}

	public static void setRationality(LivingEntity entity, float value) {
		setResource(entity, LcDamageType.SPIRIT, value, null);
	}

	public static void setTheSoul(LivingEntity entity, float value) {
		setResource(entity, LcDamageType.THE_SOUL, value, null);
	}

	public static void applySpiritDamage(LivingEntity entity, DamageSource source, float damage) {
		damage = EgoCurioUtil.resourceDamage(entity, LcDamageType.SPIRIT, damage);
		float current = getRationality(entity);
		setResource(entity, LcDamageType.SPIRIT, current - damage, source);
		int kind = damage < 0 ? DamageParticlePayload.RECOVERY_SPIRIT : DamageParticlePayload.DAMAGE_SPIRIT;
		float applied = damage < 0 ? Math.abs(getRationality(entity) - current) : damage;
		DamageParticles.send(entity, source, applied, kind, LcDamageType.SPIRIT);
	}

	/// 灵魂提示与实际扣血一起发送，此处只提交资源变化并返回溢出量。
	public static float applySoulDamage(LivingEntity entity, DamageSource source, float damage) {
		damage = EgoCurioUtil.resourceDamage(entity, LcDamageType.THE_SOUL, damage);
		float current = getTheSoul(entity);
		setResource(entity, LcDamageType.THE_SOUL, current - damage, source);
		return damage > current ? damage - current : 0.0F;
	}

	public static void refreshResources(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		if (!entity.hasData(LcAttachmentTypes.LC_RESOURCES)) {
			entity.setData(LcAttachmentTypes.LC_RESOURCES, fullResources(entity));
			return;
		}

		LcResourceState old = entity.getData(LcAttachmentTypes.LC_RESOURCES);
		float rationalityMax = getMaxRationality(entity);
		float soulMax = getMaxTheSoul(entity);
		if (old.maxRationality() == rationalityMax && old.maxTheSoul() == soulMax) {
			return;
		}

		var updated = new LcResourceState(
				rescale(old.rationality(), old.maxRationality(), rationalityMax, true),
				rescale(old.theSoul(), old.maxTheSoul(), soulMax, false), rationalityMax, soulMax);
		entity.setData(LcAttachmentTypes.LC_RESOURCES, updated);
		notifyChange(entity, LcDamageType.SPIRIT, old.rationality(), updated.rationality(), null);
		notifyChange(entity, LcDamageType.THE_SOUL, old.theSoul(), updated.theSoul(), null);
	}

	/// 旧上限为零时没有可保留的比例，重新获得上限后仍为空；理智保留正负比例。
	private static float rescale(float current, float previousMax, float nextMax, boolean signed) {
		return previousMax > 0.0F ? Math.clamp(current / previousMax, signed ? -1.0F : 0.0F, 1.0F) * nextMax : 0.0F;
	}

	private static void setResource(LivingEntity entity, LcDamageType type, float value, @Nullable DamageSource source) {
		if (entity.level().isClientSide() || !Float.isFinite(value)) {
			return;
		}

		refreshResources(entity);
		LcResourceState old = entity.getData(LcAttachmentTypes.LC_RESOURCES);
		boolean spirit = type == LcDamageType.SPIRIT;
		float maximum = spirit ? old.maxRationality() : old.maxTheSoul();
		float updatedValue = Math.clamp(value, spirit ? -maximum : 0.0F, maximum);
		float oldValue = spirit ? old.rationality() : old.theSoul();
		if (updatedValue == oldValue) {
			return;
		}

		var updated = new LcResourceState(spirit ? updatedValue : old.rationality(),
				spirit ? old.theSoul() : updatedValue, old.maxRationality(), old.maxTheSoul());
		entity.setData(LcAttachmentTypes.LC_RESOURCES, updated);
		notifyChange(entity, type, oldValue, updatedValue, source);
	}

	private static void notifyChange(LivingEntity entity, LcDamageType type, float oldValue, float newValue,
	                                 @Nullable DamageSource source) {
		if (oldValue != newValue) {
			NeoForge.EVENT_BUS.post(new LivingResourceChangeEvent(entity, type, oldValue, newValue, source));
		}
	}

	public static @Nullable LcDamageContext context(@Nullable DamageContainer container) {
		return container == null ? null : ((ILcDamageContainer) container).lobecorp$getDamageContext();
	}

	public static void incoming(LivingIncomingDamageEvent event) {
		if (event.isCanceled()) {
			return;
		}

		var context = LcDamageContext.create(event.getSource());
		((ILcDamageContainer) event.getContainer()).lobecorp$setDamageContext(context);
	}

	public static void shieldBlock(LivingShieldBlockEvent event) {
		var context = context(event.getDamageContainer());
		if (context != null && context.hasIndependentResources() && !context.hasHealthDamage()) {
			event.setBlocked(false);
		}
	}

	/// 沿用原版受击流程，每次接受的命中只进入一次生命伤害管线。
	public static void actuallyHurt(LivingEntity entity, ServerLevel level, DamageSource source, float amount,
	                                Operation<Void> original) {
		var container = entity.lobecorp$getDamageContainer();
		var context = context(container);
		if (context == null) {
			original.call(level, source, amount);
			return;
		}

		float healthDamage = context.prepare(entity, source, amount);
		container.setNewDamage(healthDamage);
		original.call(level, source, healthDamage);
		context.finish(entity, source);
	}

	public static float afterDamagePre(LivingEntity entity, DamageContainer container, float damage) {
		var context = context(container);
		if (context == null || !context.isPrepared()) {
			if (damage > 0) {
				entity.lobecorp$setShieldBlocked(false);
			}
			return damage;
		}

		float remaining = context.combineHealth(entity, container.getSource(), damage);
		container.setNewDamage(remaining);
		return remaining;
	}
}
