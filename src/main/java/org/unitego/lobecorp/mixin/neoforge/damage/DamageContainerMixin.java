package org.unitego.lobecorp.mixin.neoforge.damage;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.unitego.lobecorp.api.damage.ILcDamageContainer;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;

@Mixin(value = DamageContainer.class, remap = false)
public abstract class DamageContainerMixin implements ILcDamageContainer {
	@Unique
	private @Nullable LcDamageContext lobecorp$damageContext;

	@Shadow
	public abstract DamageSource getSource();

	@WrapMethod(method = "modifyReduction")
	private float lobecorp$excludeSoulCompensationFromAbsorption(Reduction reduction, float amount, Operation<Float> original) {
		if (reduction == Reduction.ABSORPTION && getSource().is(LcDamageTypes.SOUL_COMPENSATION)) {
			return 0;
		}

		return original.call(reduction, amount);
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
