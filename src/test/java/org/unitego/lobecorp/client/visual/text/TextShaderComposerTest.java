package org.unitego.lobecorp.client.visual.text;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.text.TextBlend;
import org.unitego.lobecorp.text.TextLayer;
import static org.junit.jupiter.api.Assertions.*;

class TextShaderComposerTest {
	@Test void failedMiddleStageDoesNotDiscardItsNeighbors() {
		var first = new TextLayer.Shader(Identifier.parse("test:first"), 0);
		var broken = new TextLayer.Shader(Identifier.parse("test:broken"), 0);
		var last = new TextLayer.Shader(Identifier.parse("test:last"), 0);
		var result = TextShaderComposer.lastValid(List.of(first, broken, last), List.<TextLayer.Shader>of(),
				candidate -> candidate.contains(broken) ? null : List.copyOf(candidate));
		assertEquals(List.of(first, last), result);
	}
	private static String asset(String path) throws Exception {
		try (var stream = TextShaderComposerTest.class.getResourceAsStream("/assets/lobecorp/shaders/" + path)) {
			return new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);
		}
	}
	@Test void generatedProgramFeedsResultForwardInDeclaredOrder() throws Exception {
		var amber = new TextLayer.Shader(Identifier.parse("lobecorp:amber"), 2, TextBlend.OVERLAY, 0.75F);
		var scan = new TextLayer.Shader(Identifier.parse("lobecorp:scanline"), 1, TextBlend.ADD, 0.25F);
		var template = asset("core/text_stack.fsh");
		var bodies = Map.of(amber.id(), asset("text/amber.glsl"), scan.id(), asset("text/scanline.glsl"));
		var forward = TextShaderComposer.compose(template, List.of(amber, scan), bodies::get);
		var reverse = TextShaderComposer.compose(template, List.of(scan, amber), bodies::get);
		assertTrue(forward.contains("lc_overlay(fragColor, lcLayer0(fragColor, localUV, phase, 2), 0.75)"));
		assertTrue(reverse.contains("lc_add(fragColor, lcLayer0(fragColor, localUV, phase, 1), 0.25)"));
		assertTrue(forward.indexOf("lc_overlay(fragColor") < forward.indexOf("lc_add(fragColor"));
		for (var blend : TextBlend.values()) assertTrue(template.contains("vec4 lc_" + blend.getSerializedName() + "("));
	}
}
