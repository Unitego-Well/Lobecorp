package org.unitego.lobecorp.world.hitbox;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class HitboxEffectContext {
	private final ServerLevel level;
	private final HitboxInstance instance;
	private final @Nullable Entity source;
	private final Entity target;
	private final Vec3 position;

	public HitboxEffectContext(ServerLevel level, HitboxInstance instance, @Nullable Entity source, Entity target, Vec3 position) {
		this.level = level;
		this.instance = instance;
		this.source = source;
		this.target = target;
		this.position = position;
	}

	public ServerLevel level() {
		return level;
	}

	public HitboxInstance instance() {
		return instance;
	}

	public @Nullable Entity source() {
		return source;
	}

	public Entity target() {
		return target;
	}

	public Vec3 position() {
		return position;
	}

	public DamageSource damageSource(DamageSource source) {
		return source.lobecorp$forHitbox(position, instance.template().purpose() == HitboxPurpose.MELEE);
	}

	boolean apply() {
		return instance.template().effect().apply(this);
	}
}
