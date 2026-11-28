package org.unitego.lobecorp.client.visual.text;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import com.mojang.blaze3d.shaders.ShaderType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import org.unitego.lobecorp.text.TextBlend;
import java.util.Map;
import java.util.WeakHashMap;
import com.mojang.blaze3d.shaders.UniformType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.unitego.lobecorp.mixin.text.TextRenderTypeAccess;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.text.TextLayer;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public final class TextShaderRegistry {
	private static final Map<Identifier, Material> MATERIALS = new HashMap<>();
	private static final Map<RenderType, Map<RenderPipeline, RenderType>> WORLD = new WeakHashMap<>();
	private static final Map<Identifier, LayerProgram> LAYERS = new HashMap<>();
	private static final Map<Identifier, Optional<String>> BODIES = new HashMap<>();
	private static final Map<RenderPipeline, Map<List<TextLayer.Shader>, RenderPipeline>> STACKS = new HashMap<>();
	private static final Identifier TEMPLATE = Lobecorp.id("core/text_stack");
	private static final Identifier VERTEX = Lobecorp.id("core/text_scanline");
	private static int serial;
	static {
		register(Lobecorp.id("scanline"), VERTEX, 3);
		registerLayer(Lobecorp.id("scanline"), Lobecorp.id("shaders/text/scanline.glsl"), 3);
		registerLayer(Lobecorp.id("amber"), Lobecorp.id("shaders/text/amber.glsl"), 3);
	}
	private TextShaderRegistry() {}

	public static synchronized void registerLayer(Identifier id, Identifier body, int maxLevel) {
		if (maxLevel < 0 || maxLevel > 15) throw new IllegalArgumentException("等级范围为 0 至 15");
		if (LAYERS.putIfAbsent(id, new LayerProgram(body, maxLevel)) != null) throw new IllegalArgumentException("重复材质层：" + id);
	}

	@SubscribeEvent public static void registerReload(AddClientReloadListenersEvent event) {
		event.addListener(Lobecorp.id("text_shader_stack"), (ResourceManagerReloadListener) manager -> clearStacks());
	}
	private static synchronized void clearStacks() { BODIES.clear(); STACKS.clear(); WORLD.clear(); }

	private static Optional<String> readBody(Identifier path) {
		try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(path)) {
			var text = new StringWriter();
			reader.transferTo(text);
			return Optional.of(text.toString());
		} catch (IOException missing) { return Optional.empty(); }
	}

	static synchronized RenderPipeline select(List<TextLayer.Shader> shaders, RenderPipeline vanilla) {
		if (shaders.size() == 1) {
			var only = shaders.getFirst();
			if (only.strength() == 1 && only.blend() == TextBlend.REPLACE && MATERIALS.containsKey(only.id())) return select(only, vanilla);
		}
		boolean intensity = vanilla == RenderPipelines.GUI_TEXT_INTENSITY || vanilla == RenderPipelines.TEXT_INTENSITY || vanilla == RenderPipelines.TEXT_INTENSITY_SEE_THROUGH;
		boolean through = vanilla == RenderPipelines.TEXT_SEE_THROUGH || vanilla == RenderPipelines.TEXT_INTENSITY_SEE_THROUGH;
		if (!intensity && !through && vanilla != RenderPipelines.GUI_TEXT && vanilla != RenderPipelines.TEXT && vanilla != RenderPipelines.TEXT_POLYGON_OFFSET) return vanilla;
		var cache = STACKS.computeIfAbsent(vanilla, ignored -> new HashMap<>());
		var result = TextShaderComposer.lastValid(shaders, vanilla, accepted -> {
			var layer = accepted.getLast();
			var definition = LAYERS.get(layer.id());
			if (definition == null || layer.level() > definition.maxLevel) return vanilla;
			var candidate = cache.get(accepted);
			if (candidate == null && cache.size() < 256) {
				candidate = compile(accepted, vanilla, intensity, through);
				cache.put(List.copyOf(accepted), candidate);
			}
			return candidate;
		});
		if (result == vanilla) for (var layer : shaders.reversed()) {
			if (layer.strength() != 1 || layer.blend() != TextBlend.REPLACE || !MATERIALS.containsKey(layer.id())) continue;
			var standalone = select(layer, vanilla);
			if (standalone != vanilla) return standalone;
		}
		return result;
	}

	private static RenderPipeline compile(List<TextLayer.Shader> stack, RenderPipeline vanilla, boolean intensity, boolean through) {
		var manager = Minecraft.getInstance().getShaderManager();
		String fragment = TextShaderComposer.compose(manager.getShader(TEMPLATE, ShaderType.FRAGMENT), stack,
				id -> BODIES.computeIfAbsent(LAYERS.get(id).body, TextShaderRegistry::readBody).orElse(null));
		if (fragment == null) return vanilla;
		var id = Lobecorp.id("generated/text_stack_" + serial++);
		var builder = vanilla.toBuilder().withUniform("Globals", UniformType.UNIFORM_BUFFER).withLocation(id).withVertexShader(VERTEX).withFragmentShader(id);
		if (intensity) builder.withShaderDefine("INTENSITY");
		if (!through) builder.withShaderDefine("LIT_FOG");
		var pipeline = builder.build();
		return RenderSystem.getDevice().precompilePipeline(pipeline, (key, type) -> key.equals(id) && type == ShaderType.FRAGMENT ? fragment : manager.getShader(key, type)).isValid() ? pipeline : vanilla;
	}
	private record LayerProgram(Identifier body, int maxLevel) {}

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

	static synchronized RenderType select(List<TextLayer.Shader> shaders, RenderType original) {
		var pipeline = select(shaders, original.pipeline());
		if (pipeline == original.pipeline()) return original;
		return WORLD.computeIfAbsent(original, ignored -> new HashMap<>()).computeIfAbsent(pipeline, selected -> {
			var setup = ((TextRenderTypeAccess) (Object) original).lobecorp$textState();
			return RenderType.create(selected.getLocation().toString(), ((TextPipelineCopy) (Object) setup).lobecorp$copyPipeline(selected));
		});
	}

	private record Material(Identifier program, int maxLevel, Map<RenderPipeline, RenderPipeline[]> variants) {}
}
