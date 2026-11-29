package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.lowdraglib2.registry.AutoRegistry;
import com.lowdragmc.photon.client.gameobject.emitter.data.ShapeSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.IShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.LinkedHashSet;
import java.util.Set;

@Mixin(ShapeSetting.class)
public abstract class ShapeSettingMixin {
	@Unique
	private static final String LOBECORP_RIM = "lobecorp_spacetime_rift_rim";
	@Shadow
	private IShape shape;

	@WrapOperation(method = "buildConfigurator", at = @At(value = "INVOKE", target = "Lcom/lowdragmc/lowdraglib2/registry/AutoRegistry$LDLibRegisterClient;keys()Ljava/util/Set;"))
	private Set<String> lobecorp$selectableShapes(AutoRegistry.LDLibRegisterClient<?, ?> registry, Operation<Set<String>> original) {
		var keys = original.call(registry);
		if (shape != null && LOBECORP_RIM.equals(shape.name())) {
			return keys;
		}

		var visible = new LinkedHashSet<>(keys);
		visible.remove(LOBECORP_RIM);
		return visible;
	}
}
