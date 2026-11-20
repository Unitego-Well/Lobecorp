package org.unitego.lobecorp.particle.damage;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.ILcDamageContextHolder;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;

import java.util.Optional;
import java.util.UUID;

/// 服务端按结算通道发送数字快照，客户端负责表现实例与动画。
public class DamageParticles {
	/// 伤害发生位置周围的接收半径，单位为格。
	private static final double SYNC_RANGE = 32.0;

	@SuppressWarnings("resource")
	public static void onDamage(LivingDamageEvent.Post event) {
		var context = ((ILcDamageContextHolder) event).lobecorp$getDamageContext();
		if (context != null && (context.hasSoulChannel() || !context.hasHealthFeedback(event.getEntity())
				|| context.hasPendingHealing())) {
			return;
		}

		send(event.getEntity(), event.getSource(), healthAndAbsorption(event), DamageParticlePayload.DAMAGE,
				context == null ? null : context.healthFeedbackType());
	}

	public static void soulHit(LivingEntity entity, DamageSource source, @Nullable LcDamageType healthChannel,
	                           float healthLoss, float soulChange, boolean recoveredHealth) {
		if (soulChange != 0.0F) {
			int kind = soulChange > 0.0F ? DamageParticlePayload.RECOVERY_SOUL : DamageParticlePayload.DAMAGE_SOUL;
			send(entity, source, Math.abs(soulChange), kind, LcDamageType.THE_SOUL);
		}

		if (healthLoss > 0.0F) {
			send(entity, source, healthLoss, DamageParticlePayload.DAMAGE, healthChannel);
		} else if (soulChange == 0.0F && !recoveredHealth) {
			send(entity, source, 0.0F, DamageParticlePayload.DAMAGE_SOUL, LcDamageType.THE_SOUL);
		}
	}

	public static void onResourceChanged(LivingResourceChangeEvent event) {
		if (event.getSource() != null || event.getNewValue() == event.getOldValue()) {
			return;
		}

		float change = event.getNewValue() - event.getOldValue();
		boolean spirit = event.getDamageType() == LcDamageType.SPIRIT;
		int kind = change > 0
				? spirit ? DamageParticlePayload.RECOVERY_SPIRIT : DamageParticlePayload.RECOVERY_SOUL
				: spirit ? DamageParticlePayload.RATIONALITY_LOSS : DamageParticlePayload.DAMAGE_SOUL;
		send(event.getEntity(), event.getEntity().damageSources().generic(), Math.abs(change), kind, event.getDamageType());
	}

	public static float healthAndAbsorption(LivingDamageEvent.Post event) {
		return event.getHealthDamage() + Math.max(0.0F,
				Math.min(event.getReduction(DamageContainer.Reduction.ABSORPTION), event.getInflictedDamage()));
	}

	public static void send(LivingEntity target, DamageSource source, float amount, int kind) {
		send(target, source, amount, kind, null);
	}

	public static void send(LivingEntity target, DamageSource source, float amount, int kind,
	                        @Nullable LcDamageType channel) {
		if (!(target.level() instanceof ServerLevel level) || !Float.isFinite(amount) || amount < 0.0F) {
			return;
		}

		Identifier damageType = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getKey(source.type());
		if (damageType == null) {
			return;
		}

		DamageParticleHitContext.Hit hit = DamageParticleHitContext.resolve(target, source);
		Vec3 position = hit.position();
		Entity causingEntity = source.getEntity();
		Optional<UUID> attacker = causingEntity == null ? Optional.empty() : Optional.of(causingEntity.getUUID());
		var displayChannel = channel == null ? channel(source) : channel;
		var payload = new DamageParticlePayload(level.dimension(), target.getUUID(), attacker,
				damageType, position, amount, target.getMaxHealth(), hit.melee(), kind,
				displayChannel == null ? -1 : displayChannel.ordinal(), level.getGameTime());
		PacketDistributor.sendToPlayersNear(level, null, position.x, position.y, position.z, SYNC_RANGE, payload);
	}

	private static @Nullable LcDamageType channel(DamageSource source) {
		if (source.is(LcDamageType.EROSION.getTag())) {
			return LcDamageType.EROSION;
		}

		for (var type : LcDamageType.values()) {
			if (source.is(type.getTag())) {
				return type;
			}
		}

		return source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(Tags.DamageTypes.IS_PHYSICAL)
				? null : LcDamageType.PHYSICS;
	}

	/// 为自定义命中传入碰撞点和近战语义；作用域覆盖同步伤害调用，并在所有退出路径释放。
	@CanIgnoreReturnValue
	public static boolean hurtAt(ServerLevel level, Entity target, DamageSource source, float amount,
	                             Vec3 position, boolean melee) {
		try (var _ = DamageParticleHitContext.at(target, source, position, melee)) {
			return target.hurtServer(level, source, amount);
		}
	}
}
