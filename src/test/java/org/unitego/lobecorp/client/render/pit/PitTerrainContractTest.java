package org.unitego.lobecorp.client.render.pit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PitTerrainContractTest {
	@Test
	public void onlyEntryDefinitionsAreRenamed() {
		String prefix = "#version 330\n// void main() {\n/* void main() {} */\n#define IGNORED void main() {}\nvoid main();\n";
		String body = "#if ALT\nvoid /* note */ main(void) {}\n#else\nvoid main() {}\n#endif\n";
		assertFalse(PitTerrainShaders.supports(prefix));
		assertEquals(prefix, PitTerrainShaders.vertex(prefix, "Position"));
		var patched = PitTerrainShaders.vertex(prefix + body, "Position");
		assertTrue(patched.startsWith(prefix + body.replace("main", "lobecorpOriginalMain")));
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
