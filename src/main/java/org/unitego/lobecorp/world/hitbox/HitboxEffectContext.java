package org.unitego.lobecorp.world.hitbox;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/// 判断框效果调用时的服务端上下文。
///
/// @param level    所在服务端维度
/// @param instance 产生命中的实例
/// @param source   可选来源实体
/// @param target   当前候选目标
/// @param position 服务端求得的世界接触位置
public record HitboxEffectContext(ServerLevel level, HitboxInstance instance, @Nullable Entity source, Entity target,
                                  Vec3 position) {
	private static final ThreadLocal<HitboxEffectContext> CURRENT = new ThreadLocal<>();

	private static void restore(@Nullable HitboxEffectContext context) {
		if (context == null) {
			CURRENT.remove();
		} else {
			CURRENT.set(context);
		}
	}

	public static boolean applyDamage(Entity target, DamageSource source, Function<DamageSource, Boolean> apply) {
		var contact = CURRENT.get();
		if (contact == null || contact.target != target || contact.source != null && contact.source != source.getEntity()) {
			return apply.apply(source);
		}

		CURRENT.remove();
		try {
			return apply.apply(source.lobecorp$forHitbox(contact.position,
					contact.instance.template().purpose() == HitboxPurpose.MELEE));
		} finally {
			restore(contact);
		}
	}

	protected boolean apply() {
		var previous = CURRENT.get();
		CURRENT.set(this);
		try {
			return instance.template().effect().apply(this);
		} finally {
			restore(previous);
		}
	}
}
