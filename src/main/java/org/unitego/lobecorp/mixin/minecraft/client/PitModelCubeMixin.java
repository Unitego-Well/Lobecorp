package org.unitego.lobecorp.mixin.minecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.render.pit.PitModelBuffer;

@Mixin(ModelPart.Cube.class)
public class PitModelCubeMixin {
	@Inject(method = "compile", at = @At("HEAD"))
	private void lobecorp$buildBoreWalls(PoseStack.Pose pose, VertexConsumer output, int light, int overlay,
	                                     int color, CallbackInfo callback) {
		if (output instanceof PitModelBuffer clipped) {
			clipped.cube((ModelPart.Cube) (Object) this, pose);
		}
	}
}
