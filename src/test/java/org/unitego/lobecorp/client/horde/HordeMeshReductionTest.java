package org.unitego.lobecorp.client.horde;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/// 无游戏资源依赖：验证简化网格闭合、薄刀面保留和各动画帧的空间一致性。
public class HordeMeshReductionTest {
	private static final int STRIDE = HordeMeshCache.VERTEX_STRIDE;
	private static final int[][] FACES = {{0, 4, 6, 2}, {1, 3, 7, 5}, {0, 1, 5, 4},
			{2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}};

	@Test
	public void fullMeshRetainsClosedGeometryWithoutIntermediateTiers() {
		var model = source(false);
		var cubes = List.of(new HordeMeshReduction.Cube(0, 24, 0), new HordeMeshReduction.Cube(24, 24, 1));
		var models = HordeMeshReduction.prepare(model, cubes, List.of("body", "foot"), new int[]{0, 0},
				Identifier.parse("lobecorp:test"), false);
		assertArrayEquals(model.vertices(), models[0].vertices());
		assertArrayEquals(model.frameVertices(), models[0].frameVertices());
		assertNull(models[1]);
		assertNull(models[2]);
		assertEquals(model.frames(), models[3].frames());
		assertEquals(model.duration(), models[3].duration());
		var full = models[0];
		for (int frame = 0; frame < model.frames(); frame++) {
			assertClosed(full, frame, 0, 24);
			assertClosed(full, frame, 24, 48);
			float minX = Float.POSITIVE_INFINITY;
			float maxX = Float.NEGATIVE_INFINITY;
			for (int vertex = 0; vertex < full.vertexCount(); vertex++) {
				float pointX = full.frameVertices()[(frame * full.vertexCount() + vertex) * 6];
				minX = Math.min(minX, pointX);
				maxX = Math.max(maxX, pointX);
			}
			assertEquals(frame * 0.125f, minX);
			assertEquals(1 + frame * 0.125f, maxX);
		}
	}

	@Test
	public void planarDoubleSidedBladeIsPreserved() {
		var model = source(true);
		var models = HordeMeshReduction.prepare(model, List.of(
						new HordeMeshReduction.Cube(0, 24, 0), new HordeMeshReduction.Cube(24, 24, 0),
						new HordeMeshReduction.Cube(48, 8, 1), new HordeMeshReduction.Cube(56, 4, 1)),
				List.of("body", "blade"), new int[]{0, 0}, Identifier.parse("lobecorp:test"), true);
		var full = models[0];
		assertNull(models[2]);
		assertEquals(60, model.vertexCount());
		assertEquals(56, full.vertexCount());
		assertArrayEquals(Arrays.copyOfRange(model.vertices(), 48 * STRIDE, 56 * STRIDE),
				Arrays.copyOfRange(full.vertices(), 48 * STRIDE, 56 * STRIDE));
		assertEquals(1, full.vertices()[48 * STRIDE + 7]);
		assertEquals(-1, full.vertices()[52 * STRIDE + 7]);
	}

	private static HordeMeshCache.Model source(boolean blade) {
		var values = new ArrayList<Float>();
		cube(values, 0, 0);
		cube(values, 1, blade ? 0 : 1);
		if (blade) {
			for (int side = 0; side < 2; side++) {
				int[] corners = side == 0 ? new int[]{0, 1, 2, 3} : new int[]{3, 2, 1, 0};
				for (int corner : corners) {
					vertex(values, 3, corner == 1 || corner == 2 ? 1 : 0, corner >= 2 ? 1 : 0,
							0, 0, side == 0 ? 1 : -1, corner, 1);
				}
			}
			for (int corner = 0; corner < 4; corner++) {
				vertex(values, 4, corner, 0, 0, 0, 1, corner, 1);
			}
		}
		int count = values.size() / STRIDE;
		float[] vertices = new float[values.size()];
		for (int index = 0; index < values.size(); index++) {
			vertices[index] = values.get(index);
		}
		float[] frames = new float[4 * count * 6];
		for (int frame = 0; frame < 4; frame++) {
			for (int vertex = 0; vertex < count; vertex++) {
				for (int axis = 0; axis < 3; axis++) {
					frames[(frame * count + vertex) * 6 + axis] = vertices[vertex * STRIDE + axis]
							+ (axis == 0 ? frame * 0.125f : 0);
					frames[(frame * count + vertex) * 6 + 3 + axis] = vertices[vertex * STRIDE + 5 + axis];
				}
			}
		}
		return new HordeMeshCache.Model(vertices, frames, count, 4, 0.6667f);
	}

	private static void cube(List<Float> values, float yOffset, int bone) {
		for (int[] face : FACES) {
			float[] first = corner(face[0], yOffset);
			float[] second = corner(face[1], yOffset);
			float[] third = corner(face[2], yOffset);
			float normalX = (second[1] - first[1]) * (third[2] - first[2]) - (second[2] - first[2]) * (third[1] - first[1]);
			float normalY = (second[2] - first[2]) * (third[0] - first[0]) - (second[0] - first[0]) * (third[2] - first[2]);
			float normalZ = (second[0] - first[0]) * (third[1] - first[1]) - (second[1] - first[1]) * (third[0] - first[0]);
			for (int index = 0; index < 4; index++) {
				float[] point = corner(face[index], yOffset);
				vertex(values, point[0], point[1], point[2], normalX, normalY, normalZ, index, bone);
			}
		}
	}

	private static float[] corner(int corner, float yOffset) {
		return new float[]{corner & 1, ((corner & 2) == 0 ? 0 : 1) + yOffset, (corner & 4) == 0 ? 0 : 1};
	}

	private static void vertex(List<Float> values, float pointX, float pointY, float pointZ, float nx, float ny, float nz, int uv, int bone) {
		for (float value : new float[]{pointX, pointY, pointZ, uv == 1 || uv == 2 ? 1 : 0, uv >= 2 ? 1 : 0, nx, ny, nz, bone}) {
			values.add(value);
		}
	}

	private static void assertClosed(HordeMeshCache.Model model, int frame, int first, int end) {
		var edges = new HashMap<String, Integer>();
		for (int quad = first; quad < end; quad += 4) {
			int[][] triangles = {{quad, quad + 1, quad + 2}, {quad, quad + 2, quad + 3}};
			for (int[] triangle : triangles) {
				String firstPoint = point(model, frame, triangle[0]);
				String secondPoint = point(model, frame, triangle[1]);
				String thirdPoint = point(model, frame, triangle[2]);
				if (firstPoint.equals(secondPoint) || secondPoint.equals(thirdPoint) || firstPoint.equals(thirdPoint)) {
					continue;
				}
				for (String[] edge : new String[][]{{firstPoint, secondPoint}, {secondPoint, thirdPoint}, {thirdPoint, firstPoint}}) {
					String key = edge[0].compareTo(edge[1]) <= 0 ? edge[0] + "|" + edge[1] : edge[1] + "|" + edge[0];
					edges.merge(key, 1, Integer::sum);
				}
			}
		}
		assertFalse(edges.isEmpty());
		assertTrue(edges.values().stream().allMatch(count -> count == 2));
	}

	private static String point(HordeMeshCache.Model model, int frame, int vertex) {
		int at = (frame * model.vertexCount() + vertex) * 6;
		return Arrays.toString(Arrays.copyOfRange(model.frameVertices(), at, at + 3));
	}
}
