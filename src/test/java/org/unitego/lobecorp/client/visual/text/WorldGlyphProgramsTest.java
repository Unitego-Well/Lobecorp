package org.unitego.lobecorp.client.visual.text;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorldGlyphProgramsTest {
	@Test void onlyTheRegisteredWorldVariantOwnsItsProgram() {
		var world = RenderPipelines.TEXT.toBuilder().withLocation(Identifier.parse("lobecorp:generated/test_glyph")).build();
		var sameLocation = RenderPipelines.TEXT.toBuilder().withLocation(world.getLocation()).build();
		WorldGlyphPrograms.mark(world);
		assertTrue(WorldGlyphPrograms.owns(world));
		assertFalse(WorldGlyphPrograms.owns(sameLocation));
		assertFalse(WorldGlyphPrograms.owns(RenderPipelines.TEXT));
		assertFalse(WorldGlyphPrograms.owns(RenderPipelines.GUI_TEXT));
	}
}
