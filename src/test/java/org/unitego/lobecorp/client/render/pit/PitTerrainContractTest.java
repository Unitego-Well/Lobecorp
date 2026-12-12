package org.unitego.lobecorp.client.render.pit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

public class PitTerrainContractTest {
	@Test
	void idleFrameDoesNotReadWorldCameraOrEntityStates() {
		var event = mock(ExtractLevelRenderStateEvent.class, withSettings().mockMaker(MockMakers.INLINE));
		PitRendering.clear();
		PitRendering.extract(event);
		verifyNoInteractions(event);
		assertFalse(PitTerrainMask.drewMaskedTerrain());
	}

	@Test
	public void preprocessorRenamesTheActiveEntryAfterTheVersionDirective() {
		String prefix = "/*\n#version 100\n*/\n#version 330";
		String body = "\n// void main() {}\n#define ENTRY main\nvoid ENTRY();\n#if ALT\nvoid ENTRY(void) {}\n#else\nvoid main() {}\n#endif\n";
		assertFalse(PitTerrainShaders.supports(" "));
		var patched = PitTerrainShaders.vertex(prefix + body, "Position");
		assertTrue(patched.startsWith(prefix + "\n#define main lobecorpOriginalMain\n" + body + "\n#undef main\n"));
		assertTrue(patched.contains("lobecorpPitPosition = Position;"));
	}

	@Test
	public void wallsAndUniformsShareTheLastPartialCell() {
		var bore = new PitBore(Vec3.ZERO, new Vec3(0, 1, 0), 0.3, -1);
		var near = new PitTerrainMask.Cell(BlockPos.ZERO, Vec3.ZERO, Collections.nCopies(299, bore));
		var middle = new PitTerrainMask.Cell(new BlockPos(1, 0, 0), new Vec3(1, 0, 0), List.of(bore, bore));
		var far = new PitTerrainMask.Cell(new BlockPos(2, 0, 0), new Vec3(2, 0, 0), List.of(bore));
		try {
			var selected = PitTerrainMask.frame(Vec3.ZERO, List.of(far, middle, near));
			assertEquals(List.of(near, new PitTerrainMask.Cell(middle.pos(), middle.relative(), List.of(bore))), selected);
			assertTrue(PitTerrainMask.frame(Vec3.ZERO, List.of()).isEmpty());
		} finally {
			PitTerrainMask.clearFrame();
		}
	}
}
