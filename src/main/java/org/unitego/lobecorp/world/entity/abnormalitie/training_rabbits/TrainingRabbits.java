package org.unitego.lobecorp.world.entity.abnormalitie.training_rabbits;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.animation.LcAnimationControllerBuilder;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.entity.abnormalitie.IAbnormalitie;

public class TrainingRabbits extends Mob implements GeoEntity, IAbnormalitie {
	private static final String CONTROLLER_MAIN = "main";
	private static final String ANIM_HIT = "hit";
	private static final String HIT_ANIMATION_CLIP = "animation.training_rabbits.new";
	private static final RawAnimation HIT = RawAnimation.begin().thenPlay(HIT_ANIMATION_CLIP);
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public TrainingRabbits(EntityType<? extends TrainingRabbits> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
				.add(LcAttributes.EROSION_VULNERABLE, 1.0)
				.add(LcAttributes.THE_SOUL_VULNERABLE, 1.0);
	}

	@Override
	public boolean hurtServer(@NonNull ServerLevel level, @NonNull DamageSource source, float amount) {
		boolean accepted = super.hurtServer(level, source, amount);
		if (accepted) {
			triggerAnim(CONTROLLER_MAIN, ANIM_HIT);
		}
		return accepted;
	}

	@Override
	public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
		controllers.add(new LcAnimationControllerBuilder<TrainingRabbits>(CONTROLLER_MAIN, 0, state -> PlayState.STOP)
				.triggerableAnim(ANIM_HIT, HIT)
				.build());
	}

	@Override
	public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
