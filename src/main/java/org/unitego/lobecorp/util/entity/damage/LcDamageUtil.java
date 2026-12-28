package org.unitego.lobecorp.util.entity.damage;

import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;
import org.unitego.seedoflight.api.combat.CombatShields;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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
import org.unitego.lobecorp.particle.damage.DamageParticleHitContext;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.tag.ContinuousDamageTags;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;
import org.unitego.seedoflight.api.combat.CombatAttachments.Balances;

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

	public static Balances fullResources(IAttachmentHolder holder) {
		if (holder instanceof LivingEntity entity) {
			float rationality = getMaxRationality(entity);
			float soul = getMaxTheSoul(entity);
			return new Balances(rationality, soul, rationality, soul);
		}

		return new Balances(0.0F, 0.0F, 0.0F, 0.0F);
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
		return entity.getData(LcAttachmentTypes.LC_RESOURCES).soul();
	}

	public static void setRationality(LivingEntity entity, float value) {
		setResource(entity, LcDamageType.SPIRIT, value, null, null);
	}

	public static void setTheSoul(LivingEntity entity, float value) {
		setResource(entity, LcDamageType.THE_SOUL, value, null, null);
	}

	public static ResourceResult applySpiritDamage(LivingEntity entity, DamageSource source, float damage) {
		var result = applyResourceDamage(entity, source, LcDamageType.SPIRIT, damage, null);
		if (result.change() > 0) {
			DamageParticles.send(entity, source, result.change(), DamageParticlePayload.RECOVERY_SPIRIT, LcDamageType.SPIRIT);
		} else if (damage >= 0 && result.requested() >= 0) {
			DamageParticles.send(entity, source, result.requested(), DamageParticlePayload.DAMAGE_SPIRIT, LcDamageType.SPIRIT);
		}

		return result;
	}

	public static ResourceResult applySoulDamage(LivingEntity entity, DamageSource source, float damage, LcDamageContext context) {
		return applyResourceDamage(entity, source, LcDamageType.THE_SOUL, damage, context);
	}

	private static ResourceResult applyResourceDamage(LivingEntity entity, DamageSource source, LcDamageType color,
	                                                 float damage, @Nullable LcDamageContext context) {
		float requested = EgoCurioUtil.resourceDamage(entity, color, damage);
		if (!Float.isFinite(requested)) {
			requested = 0;
		}

		boolean soul = color == LcDamageType.THE_SOUL;
		float current = soul ? getTheSoul(entity) : getRationality(entity);
		float change = setResource(entity, color, (double) current - requested, source, context);
		float overflow = soul && requested > current ? Math.max(0, requested - Math.max(0, -change)) : 0;
		return new ResourceResult(requested, change, overflow);
	}

	public static final class ResourceResult {
		private final float requested;
		private final float change;
		private final float overflow;

		private ResourceResult(float requested, float change, float overflow) {
			this.requested = requested;
			this.change = change;
			this.overflow = overflow;
		}

		public float requested() {
			return requested;
		}

		public float change() {
			return change;
		}

		public float overflow() {
			return overflow;
		}

		public boolean consumed() {
			return change < 0;
		}
	}

	public static void refreshResources(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		if (!entity.hasData(LcAttachmentTypes.LC_RESOURCES)) {
			entity.setData(LcAttachmentTypes.LC_RESOURCES, fullResources(entity));
			return;
		}

		Balances old = entity.getData(LcAttachmentTypes.LC_RESOURCES);
		float rationalityMax = getMaxRationality(entity);
		float soulMax = getMaxTheSoul(entity);
		if (old.maxRationality() == rationalityMax && old.maxSoul() == soulMax) {
			return;
		}

		var updated = new Balances(
				rescale(old.rationality(), old.maxRationality(), rationalityMax, true),
				rescale(old.soul(), old.maxSoul(), soulMax, false), rationalityMax, soulMax);
		entity.setData(LcAttachmentTypes.LC_RESOURCES, updated);
		notifyChange(entity, LcDamageType.SPIRIT, old.rationality(), updated.rationality(), null);
		notifyChange(entity, LcDamageType.THE_SOUL, old.soul(), updated.soul(), null);
	}

	/// 旧上限为零时没有可保留的比例，重新获得上限后仍为空；理智保留正负比例。
	private static float rescale(float current, float previousMax, float nextMax, boolean signed) {
		return previousMax > 0.0F ? Math.clamp(current / previousMax, signed ? -1.0F : 0.0F, 1.0F) * nextMax : 0.0F;
	}

	private static float setResource(LivingEntity entity, LcDamageType type, double value, @Nullable DamageSource source,
	                                 @Nullable LcDamageContext context) {
		if (entity.level().isClientSide() || !Double.isFinite(value)) {
			return 0;
		}

		refreshResources(entity);
		Balances old = entity.getData(LcAttachmentTypes.LC_RESOURCES);
		boolean spirit = type == LcDamageType.SPIRIT;
		float maximum = spirit ? old.maxRationality() : old.maxSoul();
		float updatedValue = (float) Math.clamp(value, spirit ? -maximum : 0.0F, maximum);
		float oldValue = spirit ? old.rationality() : old.soul();
		if (updatedValue == oldValue) {
			return 0;
		}

		var updated = new Balances(spirit ? updatedValue : old.rationality(),
				spirit ? old.soul() : updatedValue, old.maxRationality(), old.maxSoul());
		entity.setData(LcAttachmentTypes.LC_RESOURCES, updated);
		var event = new LivingResourceChangeEvent(entity, type, oldValue, updatedValue, source);
		if (context != null) {
			context.setSoulEvent(event);
		}
		try {
			NeoForge.EVENT_BUS.post(event);
		} finally {
			if (context != null) {
				context.setSoulEvent(null);
			}
		}
		return event.getNewValue() - event.getOldValue();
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

	public static boolean ownsIncoming(LivingIncomingDamageEvent event) {
		var source = event.getSource();
		return source.is(LcDamageTypes.SOUL_COMPENSATION) || LcDamageType.resolve(source) != null
				|| event.getEntity().level() instanceof ServerLevel && EgoWeaponEventUtil.isNativeCandidate(source);
	}

	public static void incoming(LivingIncomingDamageEvent event) {
		if (event.isCanceled()) {
			return;
		}

		if (CombatShields.resolved(event)) {
			return;
		}
		var context = LcDamageContext.create(event.getSource());
		if (context != null) {
			CombatShields.setResolved(event, event.getAmount());
		}
		((ILcDamageContainer) event.getContainer()).lobecorp$setDamageContext(context);
	}

	public static void shieldBlock(LivingShieldBlockEvent event) {
		var context = context(event.getDamageContainer());
		if (context != null && context.bypassesItemShield()) {
			event.setBlocked(false);
		}
	}

	/// 沿用原版受击流程，每次接受的命中只进入一次生命伤害管线。
	public static void actuallyHurt(LivingEntity entity, ServerLevel level, DamageSource source, float amount,
	                                Operation<Void> original) {
		var container = entity.lobecorp$getDamageContainer();
		var context = context(container);
		if (context == null || source.is(LcDamageTypes.SOUL_COMPENSATION)) {
			original.call(level, source, amount);
			return;
		}

		float preparedDamage = context.prepare(entity, source, amount);
		container.setNewDamage(preparedDamage);
		original.call(level, source, preparedDamage);
		context.finish(entity, source);
	}

	public static float afterDamagePre(LivingEntity entity, DamageContainer container, float damage) {
		if (container.getSource().is(LcDamageTypes.SOUL_COMPENSATION)) {
			return damage;
		}

		var context = context(container);
		if (context == null) {
			return damage;
		}
		float remaining = !context.isPrepared()
				? LcShieldUtil.absorbUntyped(entity, Math.max(0, damage))
				: context.combineHealth(entity, damage);
		container.setNewDamage(remaining);
		return remaining;
	}

	public static void applySoulCompensation(ServerLevel level, LivingEntity target, DamageSource parent, float amount) {
		var type = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(LcDamageTypes.SOUL_COMPENSATION);
		var source = new DamageSource(type, parent.getDirectEntity(), parent.getEntity(), parent.sourcePositionRaw());
		var equipment = parent.lobecorp$getEquipmentAttack();
		var attribution = equipment == null ? parent.lobecorp$getWeaponAttribution() : equipment.stack();
		source.lobecorp$setWeaponAttribution(attribution == null ? ItemStack.EMPTY : attribution);
		if (ContinuousDamageUtil.isContinuous(parent)) {
			source.lobecorp$add(ContinuousDamageTags.CONTINUOUS);
		}

		var hit = DamageParticleHitContext.resolve(target, parent);
		DamageParticles.hurtAt(level, target, source, amount, hit.position(), hit.melee());
	}

	public static void applyHealthDamage(LivingEntity entity, float health, Operation<Void> original) {
		var container = entity.lobecorp$getDamageContainer();
		var context = container != null && container.getSource().is(LcDamageTypes.SOUL_COMPENSATION)
				? context(container) : null;
		if (context == null) {
			original.call(entity, health);
			return;
		}

		float before = entity.getHealth();
		original.call(entity, health);
		context.addHealthLoss(before, entity.getHealth());
	}
}
