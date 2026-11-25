package org.unitego.lobecorp.mixin.world.client;

import net.irisshaders.iris.gl.blending.AlphaTest;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.shaderpack.programs.ProgramSet;
import net.irisshaders.iris.shaderpack.programs.ProgramSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.render.pit.IPitTerrainMaskSupport;
import org.unitego.lobecorp.client.render.pit.PitTerrainShaders;

import java.util.EnumMap;
import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.SodiumPrograms", remap = false)
public class PitIrisTerrainShaderMixin implements IPitTerrainMaskSupport {
	@Unique
	private boolean lobecorp$hasColorMask;
	@Unique
	private boolean lobecorp$missingColorMask;

	@Override
	public boolean lobecorp$supportsTerrainMask() {
		return lobecorp$hasColorMask && !lobecorp$missingColorMask;
	}

	@Inject(method = "transformShaders", at = @At("RETURN"), cancellable = true)
	private void lobecorp$patchTerrain(ProgramSource source, AlphaTest alphaTest, ProgramSet programs, boolean shadow,
	                                   CallbackInfoReturnable<Map<PatchShaderType, String>> callback) {
		var shaders = callback.getReturnValue();
		var vertex = shaders.get(PatchShaderType.VERTEX);
		var fragment = shaders.get(PatchShaderType.FRAGMENT);
		// Iris 会为空阶段保留键；只有实际参与链接的中间阶段才会阻断顶点到片元的直接传值。
		if (shaders.get(PatchShaderType.GEOMETRY) != null || shaders.get(PatchShaderType.TESS_CONTROL) != null
				|| shaders.get(PatchShaderType.TESS_EVAL) != null
				|| !PitTerrainShaders.supports(vertex) || !PitTerrainShaders.supports(fragment)
				|| !vertex.contains("u_RegionOffset") || !vertex.contains("_get_draw_translation")) {
			lobecorp$missingColorMask |= !shadow;
			return;
		}
		var position = vertex.contains("getVertexPosition(") ? "getVertexPosition().xyz"
				: "_vert_position + u_RegionOffset + _get_draw_translation(_draw_id)";
		var patched = new EnumMap<>(shaders);
		patched.put(PatchShaderType.VERTEX, PitTerrainShaders.vertex(vertex, position));
		patched.put(PatchShaderType.FRAGMENT, PitTerrainShaders.fragment(fragment));
		lobecorp$hasColorMask |= !shadow;
		callback.setReturnValue(patched);
	}
}
