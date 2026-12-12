package org.unitego.lobecorp.world.entity.ordeal.indigo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SweeperFlockTerrainTest {
	@Test
	void checksEveryCrossedCellOnceIncludingNegativeCoordinatesAndHeightChanges() {
		var random = new Random(1207);
		for (int trial = 0; trial < 512; trial++) {
			var origin = new Vec3(random.nextDouble(-2, 2), random.nextDouble(-1, 1), random.nextDouble(-2, 2));
			var destination = origin.add(random.nextDouble(-.75, .75), random.nextDouble(-.25, .25), random.nextDouble(-.75, .75));
			var body = new AABB(origin.add(-.4, 0, -.4), origin.add(.4, 1.8, .4));
			var expected = new LinkedHashSet<BlockPos>();
			var delta = destination.subtract(origin);
			int samples = Math.max(1, (int) Math.ceil(delta.length() / .25));
			for (int step = 1; step <= samples; step++) {
				var point = origin.add(delta.scale(step / (double) samples));
				var bounds = body.move(point.subtract(origin));
				for (var pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, point.y, bounds.minZ),
						BlockPos.containing(bounds.maxX, point.y, bounds.maxZ))) {
					expected.add(pos.immutable());
				}
			}

			var actual = new ArrayList<BlockPos>();
			assertTrue(SweeperAi.checkFlockTerrain(origin, body, destination, pos -> actual.add(pos.immutable())));
			assertEquals(List.copyOf(expected), actual);
		}
	}

	@Test
	void newlyEnteredHazardIsRejectedAndNextMoveRechecksExistingGround() {
		var origin = new Vec3(.4, 0, .5);
		var destination = origin.add(.75, 0, 0);
		var body = new AABB(0, 0, .1, .8, 1.8, .9);
		var visited = new ArrayList<BlockPos>();
		assertFalse(SweeperAi.checkFlockTerrain(origin, body, destination, pos -> {
			visited.add(pos.immutable());
			return pos.getX() == 0;
		}));
		assertEquals(List.of(BlockPos.ZERO, BlockPos.ZERO.east()), visited);
		assertFalse(SweeperAi.checkFlockTerrain(origin, body, destination, pos -> !pos.equals(BlockPos.ZERO)));
	}
}
