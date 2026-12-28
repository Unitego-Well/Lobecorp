package org.unitego.lobecorp.mixin.text;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.unitego.lobecorp.client.render.IrisRenderBridge;
import org.unitego.seedoflight.client.visual.text.WorldGlyphPrograms;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlDevice")
abstract class WorldGlyphProgramMixin {
	@WrapMethod(method = "getOrCompilePipeline")
	private GlRenderPipeline lobecorp$worldGlyphProgram(RenderPipeline pipeline, Operation<GlRenderPipeline> original) {
		if (WorldGlyphPrograms.owns(pipeline)) {
			return IrisRenderBridge.worldColorProgram(() -> original.call(pipeline));
		}
		return original.call(pipeline);
	}
}
