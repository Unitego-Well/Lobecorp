package org.unitego.lobecorp.mixin.world.client;

import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.unitego.lobecorp.client.render.pit.PitTerrainShaders;

import java.util.EnumMap;
import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.SodiumPrograms", remap = false)
public class PitIrisTerrainShaderMixin {
	@ModifyVariable(method = "createGlShaders", at = @At("HEAD"), argsOnly = true)
	private Map<PatchShaderType, String> lobecorp$patchTerrain(Map<PatchShaderType, String> shaders) {
		var vertex = shaders.get(PatchShaderType.VERTEX);
		var fragment = shaders.get(PatchShaderType.FRAGMENT);
		// Iris 会为空阶段保留键；只有实际参与链接的中间阶段才会阻断顶点到片元的直接传值。
		if (shaders.get(PatchShaderType.GEOMETRY) != null || shaders.get(PatchShaderType.TESS_CONTROL) != null
				|| shaders.get(PatchShaderType.TESS_EVAL) != null
				|| !PitTerrainShaders.supports(vertex) || !PitTerrainShaders.supports(fragment)) {
			return shaders;
		}
		var position = vertex.contains("getVertexPosition(") ? "getVertexPosition().xyz"
				: "_vert_position + u_RegionOffset + _get_draw_translation(_draw_id)";
		if (!vertex.contains("u_RegionOffset") || !vertex.contains("_get_draw_translation")) {
			return shaders;
		}
		var patched = new EnumMap<>(shaders);
		patched.put(PatchShaderType.VERTEX, PitTerrainShaders.vertex(vertex, position));
		patched.put(PatchShaderType.FRAGMENT, PitTerrainShaders.fragment(fragment));
		return patched;
	}
}
