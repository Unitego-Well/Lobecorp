package org.unitego.lobecorp.world.entity.skill;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;

public final class SkillFact {
	private final String kind;
	private final @Nullable Entity target;
	private final Vec3 position;
	private final @Nullable HitboxEffectContext contact;

	public SkillFact(String kind, @Nullable Entity target, Vec3 position) {
		this(kind, target, position, null);
	}

	public SkillFact(String kind, @Nullable Entity target, Vec3 position, @Nullable HitboxEffectContext contact) {
		this.kind = kind;
		this.target = target;
		this.position = position;
		this.contact = contact;
	}

	public String kind() {
		return kind;
	}

	public @Nullable Entity target() {
		return target;
	}

	public Vec3 position() {
		return position;
	}

	public @Nullable HitboxEffectContext contact() {
		return contact;
	}

	public DamageSource damageSource(DamageSource source) {
		return contact == null ? source : contact.damageSource(source);
	}
}
