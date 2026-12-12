package org.unitego.lobecorp.api;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.particle.damage.DamageParticleHitContext;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;

/// 通过 Interface Injection 暴露生物资源、护盾反馈和当前伤害容器。
public interface ILivingEntityExpand {
	default boolean lobecorp$isShieldBlocked() {
		throw new NoMixinException();
	}

	default void lobecorp$setShieldBlocked(boolean blocked) {
		throw new NoMixinException();
	}

	default boolean lobecorp$isCapturingShieldBlock() {
		throw new NoMixinException();
	}

	default void lobecorp$setCapturingShieldBlock(boolean capture) {
		throw new NoMixinException();
	}

	default float lobecorp$getRationality() {
		return LcDamageUtil.getRationality((LivingEntity) this);
	}

	default float lobecorp$getTheSoul() {
		return LcDamageUtil.getTheSoul((LivingEntity) this);
	}

	default float lobecorp$getMaxRationality() {
		return LcDamageUtil.getMaxRationality((LivingEntity) this);
	}

	default float lobecorp$getMaxTheSoul() {
		return LcDamageUtil.getMaxTheSoul((LivingEntity) this);
	}

	default void lobecorp$setRationality(float value) {
		LcDamageUtil.setRationality((LivingEntity) this, value);
	}

	default void lobecorp$setTheSoul(float value) {
		LcDamageUtil.setTheSoul((LivingEntity) this, value);
	}

	default void lobecorp$healRationality(float amount) {
		lobecorp$setRationality(lobecorp$getRationality() + Math.max(0.0F, amount));
	}

	default void lobecorp$healTheSoul(float amount) {
		lobecorp$setTheSoul(lobecorp$getTheSoul() + Math.max(0.0F, amount));
	}

	@Nullable
	default DamageContainer lobecorp$getDamageContainer() {
		throw new NoMixinException();
	}

	default @Nullable DamageParticleHitContext lobecorp$getDamageParticleHit() {
		throw new NoMixinException();
	}

	default void lobecorp$setDamageParticleHit(@Nullable DamageParticleHitContext hit) {
		throw new NoMixinException();
	}
}
