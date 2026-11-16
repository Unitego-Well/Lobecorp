package org.unitego.lobecorp.world.entity.ordeal.violet;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.animation.LcAnimationControllerBuilder;
import org.unitego.lobecorp.registry.sound.VioletOrdealSoundEvents;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.entity.combat.CombatPolicy;
import org.unitego.lobecorp.world.entity.combat.ICombatant;

public class GrantUsLove extends PathfinderMob implements IVioletOrdeal, Enemy, GeoEntity, ICombatant {
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation DEFENSE = RawAnimation.begin().thenPlayAndHold("defense");
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public GrantUsLove(EntityType<? extends GrantUsLove> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, 350.0)
				.add(Attributes.ATTACK_DAMAGE, 7.0)
				.add(Attributes.ATTACK_KNOCKBACK, 1.0)
				.add(Attributes.GRAVITY, 0.1)
				.add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(LcAttributes.PHYSICS_VULNERABLE, 0.8)
				.add(LcAttributes.SPIRIT_VULNERABLE, 2.0)
				.add(LcAttributes.EROSION_VULNERABLE, 0.8)
				.add(LcAttributes.THE_SOUL_VULNERABLE, 1.0);
	}

	@Override
	protected void registerGoals() {
		GrantUsLoveAi.registerGoals(this);
	}

	@Override
	public int getHeadRotSpeed() {
		return 3;
	}

	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	@Override
	public void setDeltaMovement(@NonNull Vec3 movement) {
		super.setDeltaMovement(new Vec3(0, Math.min(0, movement.y), 0));
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean isPushedByFluid(@NonNull FluidType type) {
		return false;
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, @NonNull DamageSource source) {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return VioletOrdealSoundEvents.GRANT_IDLE.get();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return VioletOrdealSoundEvents.GRANT_DEATH.get();
	}

	@Override
	public CombatPolicy getCombatPolicy() {
		return CombatPolicy.ALL_NON_ALLIES;
	}

	@Override
	public boolean isNaturalCombatAlly(Entity entity) {
		return isCamp(entity);
	}

	@Override
	public boolean isValidTarget(Entity entity) {
		return CombatUtil.wantsTarget(this, entity);
	}

	@Override
	public boolean acceptsConductorControl() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new LcAnimationControllerBuilder<GrantUsLove>("main", 2,
				state -> state.setAndContinue(IDLE))
				.triggerableAnim("defense", DEFENSE)
				.build());
	}

	@Override
	public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}
}
