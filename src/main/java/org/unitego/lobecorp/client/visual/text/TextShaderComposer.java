package org.unitego.lobecorp.client.visual.text;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.text.TextLayer;

final class TextShaderComposer {
	private TextShaderComposer() {}
	static <T> T lastValid(List<TextLayer.Shader> stack, T fallback, Function<List<TextLayer.Shader>, T> resolve) {
		var accepted = new ArrayList<TextLayer.Shader>();
		T result = fallback;
		for (var layer : stack) {
			if (layer.strength() == 0) continue;
			accepted.add(layer);
			T next = resolve.apply(accepted);
			if (next == null || next == fallback) accepted.removeLast();
			else result = next;
			if (accepted.size() == 8) break;
		}
		return result;
	}
	static String compose(String template, List<TextLayer.Shader> stack, Function<Identifier, String> bodies) {
		if (template == null || !template.contains("void main()") || !template.contains("fragColor = stackBase;")) return null;
		var functions = new StringBuilder();
		var calls = new StringBuilder("fragColor = stackBase;\n");
		int index = 0;
		for (var layer : stack) {
			String body = bodies.apply(layer.id());
			if (body == null) return null;
			String name = "lcLayer" + index++;
			functions.append("vec4 ").append(name).append("(vec4 current, vec2 uv, float time, int level) {\n").append(body).append("\n}\n");
			calls.append("fragColor = lc_").append(layer.blend().getSerializedName()).append("(fragColor, ").append(name)
					.append("(fragColor, localUV, phase, ").append(layer.level()).append("), ").append(Float.toString(layer.strength())).append(");\n");
		}
		return template.replace("void main()", functions + "void main()").replace("fragColor = stackBase;", calls);
	}
}
