package org.unitego.lobecorp.mixin.neoforge.damage;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.unitego.lobecorp.api.damage.ILcDamageContainer;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

@Mixin(value = DamageContainer.class, remap = false)
public abstract class DamageContainerMixin implements ILcDamageContainer {
	@Unique
	private @Nullable LcDamageContext lobecorp$damageContext;

	@Shadow
	public abstract float getNewDamage();

	@WrapMethod(method = "modifyReduction")
	private float lobecorp$excludeSoulOverflowFromAbsorption(Reduction reduction, float amount, Operation<Float> original) {
		var context = lobecorp$damageContext;
		if (reduction != Reduction.ABSORPTION || context == null) {
			return original.call(reduction, amount);
		}

		float damage = getNewDamage();
		float eligible = context.absorptionEligibleDamage(damage);
		if (eligible >= damage) {
			return original.call(reduction, amount);
		}
		if (eligible <= 0) {
			return 0;
		}

		return Math.min(eligible, original.call(reduction, Math.min(amount, eligible)));
	}

	@Override
	public @Nullable LcDamageContext lobecorp$getDamageContext() {
		return lobecorp$damageContext;
	}

	@Override
	public void lobecorp$setDamageContext(@Nullable LcDamageContext context) {
		lobecorp$damageContext = context;
	}
}
