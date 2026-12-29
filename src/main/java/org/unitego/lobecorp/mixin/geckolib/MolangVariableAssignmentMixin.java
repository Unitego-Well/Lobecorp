package org.unitego.lobecorp.mixin.geckolib;

import com.geckolib.animation.state.ControllerState;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.value.VariableAssignment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.seedoflight.api.animation.adapter.geckolib.LcGeckoPoseEvaluator;

@Mixin(value = VariableAssignment.class, remap = false)
public class MolangVariableAssignmentMixin {
	@Inject(method = "get(Lcom/geckolib/animation/state/ControllerState;)D", at = @At("HEAD"), cancellable = true)
	private void lobecorp$assignSampleVariable(ControllerState state, CallbackInfoReturnable<Double> callback) {
		if (!LcGeckoPoseEvaluator.ownsState(state)) {
			return;
		}

		var assignment = (VariableAssignment) (Object) this;
		var variable = assignment.variable();
		if (!variable.name().startsWith("query.") && !variable.name().startsWith("q.")) {
			var value = assignment.value().get(state);
			state.queryValues().put(variable, value);
			var name = variable.name();
			var alias = name.startsWith("v.") ? "variable." + name.substring(2)
					: name.startsWith("variable.") ? "v." + name.substring(9)
					: name.startsWith("t.") ? "temp." + name.substring(2)
					: name.startsWith("temp.") ? "t." + name.substring(5) : name;
			if (!alias.equals(name)) {
				state.queryValues().put(MathParser.getVariableFor(alias), value);
			}
		}
		callback.setReturnValue(0.0);
	}
}
