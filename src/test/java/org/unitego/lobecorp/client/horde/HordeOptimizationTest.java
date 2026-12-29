package org.unitego.lobecorp.client.horde;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;
import org.unitego.seedoflight.api.client.horde.HordeVertexLayout;

import static org.junit.jupiter.api.Assertions.*;

public class HordeOptimizationTest {
	@Test
	public void coverageReusesGeometryButHonorsLightHeightChanges() {
		var cache = new HordeLightCoverage();
		var bounds = new AABB(-17, -32, -1, 16, 48, 1);
		cache.beginTick(0);
		long[] first = cache.candidates(bounds, -1, 2);
		cache.beginTick(1);
		assertSame(first, cache.candidates(bounds, -1, 2));
		for (long key : first) {
			assertTrue(SectionPos.y(key) >= -1 && SectionPos.y(key) < 2);
		}
		cache.beginTick(2);
		assertNotSame(first, cache.candidates(bounds, 0, 1));
	}

	@Test
	public void loadedColumnIsSharedAcrossHeightsAndRecheckedEveryTick() {
		var cache = new HordeLightCoverage();
		var calls = new AtomicInteger();
		long low = SectionPos.asLong(-1875000, -4, 1874999);
		long high = SectionPos.asLong(-1875000, 19, 1874999);
		cache.beginTick(0);
		assertTrue(cache.loaded(low, column -> {
			calls.incrementAndGet();
			assertEquals(-1875000, SectionPos.x(column));
			assertEquals(1874999, SectionPos.z(column));
			return true;
		}));
		assertTrue(cache.loaded(high, _ -> fail("同列同刻重复查询")));
		cache.beginTick(1);
		assertFalse(cache.loaded(high, _ -> {
			calls.incrementAndGet();
			return false;
		}));
		assertFalse(cache.loaded(low, _ -> fail("未加载结果也应缓存")));
		assertEquals(2, calls.get());
		cache.clear();
		cache.beginTick(1);
		assertTrue(cache.loaded(low, _ -> true));
	}

	@Test
	public void farWorldCoverageKeepsVanillaSectionCoordinateBits() {
		var cache = new HordeLightCoverage();
		cache.beginTick(0);
		long[] values = cache.candidates(new AABB(29999984, 0, -30000000, 29999999, 15, -29999985), -4, 20);
		assertEquals(1, values.length);
		assertEquals(1874999, SectionPos.x(values[0]));
		assertEquals(-1875000, SectionPos.z(values[0]));
	}

	@Test
	public void packedChunksPreserveAllQuadsAndResetOnlyAtCapacity() {
		var layout = new HordeVertexLayout(new int[]{8, 4, 8, 4}, 14, 14 * 12);
		assertArrayEquals(new int[]{0, 8, 0, 8}, layout.offsets());
		assertArrayEquals(new int[]{2, 4}, layout.ends());
		assertEquals(12, layout.maximumVertices());
		var exact = new HordeVertexLayout(new int[]{12}, 14, 14 * 12);
		assertArrayEquals(new int[]{1}, exact.ends());
	}

	@Test
	public void oversizedOrPartialQuadsFailInsteadOfDroppingInstances() {
		assertThrows(IllegalArgumentException.class, () -> new HordeVertexLayout(new int[]{16}, 14, 14 * 12));
		assertThrows(IllegalArgumentException.class, () -> new HordeVertexLayout(new int[]{5}, 14, 1000));
		assertArrayEquals(new int[0], new HordeVertexLayout(new int[0], 14, 1000).ends());
	}

}
