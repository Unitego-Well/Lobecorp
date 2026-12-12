package org.unitego.lobecorp.particle.damage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;

/// 一次同步伤害调用内的命中上下文；退出作用域后恢复外层上下文，不跨 tick 保存。
public class DamageParticleHitContext implements AutoCloseable {
	@Nullable
	private final DamageParticleHitContext previous;
	@Nullable
	private final LivingEntity target;
	@Nullable
	private final DamageSource source;
	@Nullable
	private final Projectile projectile;
	@Nullable
	private final Vec3 position;
	private final boolean melee;
	private boolean closed;

	private DamageParticleHitContext(@Nullable Entity target, @Nullable DamageSource source,
	                                 @Nullable Projectile projectile,
	                                 @Nullable Vec3 position, boolean melee) {
		this.target = target instanceof LivingEntity living ? living : null;
		this.previous = this.target == null ? null : this.target.lobecorp$getDamageParticleHit();
		this.source = source;
		this.projectile = projectile;
		this.position = position;
		this.melee = melee;
		if (this.target != null) {
			this.target.lobecorp$setDamageParticleHit(this);
		}
	}

	/// 为调用方已知的世界命中点建立作用域，只匹配相同目标与 DamageSource 实例。
	public static DamageParticleHitContext at(Entity target, DamageSource source, Vec3 position, boolean melee) {
		if (position == null || !position.isFinite()) {
			position = target == null ? Vec3.ZERO : target.getBoundingBox().getCenter();
		}

		return new DamageParticleHitContext(target, source, null, position, melee);
	}

	/// 保留本次投射物几何碰撞点，仅用于直接来源和受击目标均匹配的伤害。
	public static DamageParticleHitContext projectile(Projectile projectile, EntityHitResult hit) {
		return new DamageParticleHitContext(hit.getEntity(), null, projectile, hit.getLocation(), false);
	}

	/// 包围玩家的一次直接伤害调用，绑定目标和来源实例，避免附魔追加伤害继承近战标记。
	public static DamageParticleHitContext melee(ServerPlayer player, Entity target, DamageSource source) {
		return at(target, source, estimateMeleePosition(target, player), isDirectPlayerAttack(source, player));
	}

	/// 优先使用明确作用域；没有命中数据时使用身体中心，玩家近战仅估算视线与 AABB 交点。
	public static Hit resolve(LivingEntity target, DamageSource source) {
		var hitboxMelee = source.lobecorp$getHitboxMelee();
		var hitboxPosition = source.sourcePositionRaw();
		if (hitboxMelee != null && hitboxPosition != null) {
			return new Hit(hitboxPosition, hitboxMelee);
		}

		for (var context = target.lobecorp$getDamageParticleHit(); context != null; context = context.previous) {
			if (context.closed || context.position == null) {
				continue;
			}

			if (context.source == source) {
				return new Hit(context.position, context.melee);
			}

			if (context.projectile != null && source.getDirectEntity() == context.projectile) {
				return new Hit(context.position, false);
			}
		}

		if (source.getEntity() instanceof ServerPlayer player && isDirectPlayerAttack(source, player)
				&& (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.SPEAR)
				|| source.is(DamageTypes.MACE_SMASH))) {
			return new Hit(estimateMeleePosition(target, player), true);
		}

		return new Hit(target.getBoundingBox().getCenter(), false);
	}

	private static boolean isDirectPlayerAttack(DamageSource source, ServerPlayer player) {
		return source.getEntity() == player && source.getDirectEntity() == player
				&& !source.is(DamageTypes.THORNS) && !source.is(DamageTypeTags.IS_PROJECTILE)
				&& !source.is(DamageTypeTags.IS_EXPLOSION);
	}

	private static Vec3 estimateMeleePosition(Entity target, ServerPlayer player) {
		var bounds = target.getBoundingBox();
		Vec3 center = bounds.getCenter();
		Vec3 eye = player.getEyePosition();
		double rayLength = eye.distanceTo(center) + bounds.getSize();
		Vec3 end = eye.add(player.getLookAngle().scale(rayLength));
		return bounds.clip(eye, end).orElse(center);
	}

	@Override
	public void close() {
		if (closed || target == null) {
			return;
		}

		var current = target.lobecorp$getDamageParticleHit();
		if (current != this) {
			Lobecorp.LOGGER.warn("Damage hit context closed out of order and was invalidated; current scope retained: target={}, source={}",
					target.getUUID(), source);
		}
		closed = true;
		while (current != null && current.closed) {
			current = current.previous;
		}
		target.lobecorp$setDamageParticleHit(current);
	}

	/// 已冻结的世界位置与近战语义；估算点和中心回退不表示模型表面碰撞。
	public record Hit(Vec3 position, boolean melee) {
	}
}
