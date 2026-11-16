package org.unitego.lobecorp.world.entity.abnormalitie.training_rabbits;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.entity.abnormalitie.IAbnormalitie;

public class TrainingRabbits extends Mob implements GeoEntity, IAbnormalitie {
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
	public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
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
