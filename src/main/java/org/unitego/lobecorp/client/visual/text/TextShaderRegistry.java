package org.unitego.lobecorp.client.visual.text;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import com.mojang.blaze3d.shaders.UniformType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.unitego.lobecorp.mixin.text.TextRenderTypeAccess;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.text.TextLayer;

public final class TextShaderRegistry {
	private static final Map<Identifier, Material> MATERIALS = new HashMap<>();
	private static final Map<RenderType, Map<RenderPipeline, RenderType>> WORLD = new WeakHashMap<>();
	static { register(Lobecorp.id("scanline"), Lobecorp.id("core/text_scanline"), 3); }
	private TextShaderRegistry() {}

	public static synchronized void register(Identifier id, Identifier program, int maxLevel) {
		if (maxLevel < 0 || maxLevel > 15) throw new IllegalArgumentException("等级范围为 0 至 15");
		if (MATERIALS.putIfAbsent(id, new Material(program, maxLevel, new HashMap<>())) != null)
			throw new IllegalArgumentException("重复文字材质：" + id);
	}

	static synchronized RenderPipeline select(TextLayer.Shader shader, RenderPipeline vanilla) {
		Material material = MATERIALS.get(shader.id());
		boolean intensity = vanilla == RenderPipelines.GUI_TEXT_INTENSITY || vanilla == RenderPipelines.TEXT_INTENSITY || vanilla == RenderPipelines.TEXT_INTENSITY_SEE_THROUGH;
		boolean through = vanilla == RenderPipelines.TEXT_SEE_THROUGH || vanilla == RenderPipelines.TEXT_INTENSITY_SEE_THROUGH;
		if (material == null || !intensity && !through && vanilla != RenderPipelines.GUI_TEXT && vanilla != RenderPipelines.TEXT && vanilla != RenderPipelines.TEXT_POLYGON_OFFSET) return vanilla;
		var variants = material.variants.computeIfAbsent(vanilla, ignored -> new RenderPipeline[material.maxLevel + 1]);
		int level = shader.level();
		if (level >= variants.length) return vanilla;
		if (variants[level] == null) {
			var builder = vanilla.toBuilder().withUniform("Globals", UniformType.UNIFORM_BUFFER)
					.withLocation(shader.id().withSuffix("/" + vanilla.getLocation().getPath() + "_" + level))
					.withVertexShader(material.program).withFragmentShader(material.program)
					.withShaderDefine("LEVEL", level);
			if (!through) builder.withShaderDefine("LIT_FOG");
			if (intensity) builder.withShaderDefine("INTENSITY");
			variants[level] = builder.build();
		}
		return RenderSystem.getDevice().precompilePipeline(variants[level]).isValid() ? variants[level] : vanilla;
	}

	static synchronized RenderType select(TextLayer.Shader shader, RenderType original) {
		var pipeline = select(shader, original.pipeline());
		if (pipeline == original.pipeline()) return original;
		return WORLD.computeIfAbsent(original, ignored -> new HashMap<>()).computeIfAbsent(pipeline, selected -> {
			var setup = ((TextRenderTypeAccess) (Object) original).lobecorp$textState();
			return RenderType.create(selected.getLocation().toString(), ((TextPipelineCopy) (Object) setup).lobecorp$copyPipeline(selected));
		});
	}

	private record Material(Identifier program, int maxLevel, Map<RenderPipeline, RenderPipeline[]> variants) {}
}
