package org.unitego.lobecorp.mixin.world.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.client.render.pit.PitTerrainMask;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.GlProgram", remap = false)
public class PitSodiumProgramMixin {
	@SuppressWarnings("UnresolvedMixinReference")
	@WrapOperation(method = "bind", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL20C;glUseProgram(I)V"))
	private void lobecorp$bindMask(int program, Operation<Void> original) {
		original.call(program);
		PitTerrainMask.bind(program);
	}
}
