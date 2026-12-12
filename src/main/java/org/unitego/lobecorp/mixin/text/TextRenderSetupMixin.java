package org.unitego.lobecorp.mixin.text;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import org.spongepowered.asm.mixin.*;
import org.unitego.lobecorp.client.visual.text.TextPipelineCopy;

@Mixin(RenderSetup.class)
abstract class TextRenderSetupMixin implements TextPipelineCopy, Cloneable {
	@Shadow @Final @Mutable private RenderPipeline pipeline;
	@Override public RenderSetup lobecorp$copyPipeline(RenderPipeline replacement) {
		try {
			var copy = (TextRenderSetupMixin) super.clone();
			copy.pipeline = replacement;
			return (RenderSetup) (Object) copy;
		} catch (CloneNotSupportedException impossible) { throw new AssertionError(impossible); }
	}
}
