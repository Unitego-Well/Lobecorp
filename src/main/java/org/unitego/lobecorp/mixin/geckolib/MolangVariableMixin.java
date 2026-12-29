package org.unitego.lobecorp.mixin.geckolib;

import com.geckolib.animation.state.ControllerState;
import com.geckolib.loading.math.value.Variable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.seedoflight.api.animation.adapter.geckolib.LcGeckoPoseEvaluator;

@Mixin(value = Variable.class, remap = false)
public class MolangVariableMixin {
	@Inject(method = "get(Lcom/geckolib/animation/state/ControllerState;)D", at = @At("HEAD"), cancellable = true)
	private void lobecorp$sampleVariable(ControllerState state, CallbackInfoReturnable<Double> callback) {
		if (LcGeckoPoseEvaluator.ownsState(state)) {
			var variable = (Variable) (Object) this;
			if (state.queryValues().containsKey(variable)) {
				callback.setReturnValue(state.getQueryValue(variable));
			}
		}
	}
}
