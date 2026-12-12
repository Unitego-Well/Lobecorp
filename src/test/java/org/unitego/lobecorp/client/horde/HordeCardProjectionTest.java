package org.unitego.lobecorp.client.horde;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// 使用独立数值核对全帧投影、留边与实际片网格，不依赖游戏图像初始化。
public class HordeCardProjectionTest {
	private static final double EPSILON = 0.00001;
	private static final int STRIDE = HordeMeshCache.VERTEX_STRIDE;
	private static final double DIAGONAL = Math.sqrt(0.5);
	private static final double SIDE = 640.0 / 58;
	private static final double[] DOWN = {0, -1, 0};
	private static final double[][] NORMAL = {{0, 0, 1}, {DIAGONAL, 0, DIAGONAL}, {1, 0, 0},
			{DIAGONAL, 0, -DIAGONAL}, {0, 0, -1}, {-DIAGONAL, 0, -DIAGONAL}, {-1, 0, 0}, {-DIAGONAL, 0, DIAGONAL}};

	@Test
	public void animationUnionControlsCenterAndPaddedSideInsteadOfRestPose() {
		var projection = HordeMeshReduction.cardProjection(source());
		assertArrayEquals(new double[]{1, 4, 1}, projection.center(), EPSILON);
		assertEquals(320.0 / 29, projection.side(), EPSILON);
		// 最长边十单位占58像素，三像素留边贴回后仍恢复脚底-1和头顶9。
		assertEquals(3, 32 + (-1 - projection.centerY()) * 64 / projection.side(), EPSILON);
		assertEquals(61, 32 + (9 - projection.centerY()) * 64 / projection.side(), EPSILON);
		var bottomLeft = projection.corner(0, 3);
		var topLeft = projection.corner(0, 0);
		assertEquals(-1, bottomLeft[1] + (topLeft[1] - bottomLeft[1]) * 3 / 64, EPSILON);
		assertEquals(9, bottomLeft[1] + (topLeft[1] - bottomLeft[1]) * 61 / 64, EPSILON);
	}

	@Test
	public void allEightProjectionsRestoreKnownTangentialCoordinatesWithoutMirroring() {
		var projection = HordeMeshReduction.cardProjection(source());
		double[] tangents = {-3, DIAGONAL, 4, 7 * DIAGONAL, 3, -DIAGONAL, -4, -7 * DIAGONAL};
		double[] expectedDepth = {4, 7 * DIAGONAL, 3, -DIAGONAL, -4, -7 * DIAGONAL, -3, DIAGONAL};
		double[] offset = {3, -5, 4};
		for (int face = 0; face < NORMAL.length; face++) {
			var axes = HordeMeshReduction.cardAxes(face);
			var right = right(face);
			assertArrayEquals(right, axes[0], EPSILON);
			assertArrayEquals(DOWN, axes[1], EPSILON);
			assertArrayEquals(NORMAL[face], axes[2], EPSILON);
			double pixelX = 32 + tangents[face] * 64 / SIDE;
			assertEquals(pixelX, 32 + dot(offset, axes[0]) * 64 / projection.side(), EPSILON);
			assertEquals(61, 32 + dot(offset, axes[1]) * 64 / projection.side(), EPSILON);
			assertEquals(expectedDepth[face], dot(offset, axes[2]), EPSILON);
			var topLeft = projection.corner(face, 0);
			var topRight = projection.corner(face, 1);
			var bottomLeft = projection.corner(face, 3);
			for (int axis = 0; axis < 3; axis++) {
				double restored = topLeft[axis] + (topRight[axis] - topLeft[axis]) * pixelX / 64
						+ (bottomLeft[axis] - topLeft[axis]) * 61 / 64;
				assertEquals(projection.center()[axis] + right[axis] * tangents[face] + DOWN[axis] * 5, restored, EPSILON);
			}
			var across = new double[]{topRight[0] - topLeft[0], topRight[1] - topLeft[1], topRight[2] - topLeft[2]};
			var down = new double[]{bottomLeft[0] - topLeft[0], bottomLeft[1] - topLeft[1], bottomLeft[2] - topLeft[2]};
			var outward = new double[]{across[1] * down[2] - across[2] * down[1],
					across[2] * down[0] - across[0] * down[2], across[0] * down[1] - across[1] * down[0]};
			assertEquals(SIDE * SIDE, dot(outward, NORMAL[face]), EPSILON);
		}
	}

	@Test
	public void flatAnimationKeepsUnitProjectionAxesAndFullHeight() {
		var source = source();
		var frames = source.frameVertices().clone();
		for (int at = 2; at < frames.length; at += 6) {
			frames[at] = 2;
		}
		var flat = new HordeMeshCache.Model(source.vertices(), frames, 48, 2, 1);
		var projection = HordeMeshReduction.cardProjection(flat);
		assertArrayEquals(new double[]{1, 4, 2}, projection.center(), EPSILON);
		assertEquals(320.0 / 29, projection.side(), EPSILON);
		assertArrayEquals(new double[]{1, 0, 0}, HordeMeshReduction.cardAxes(4)[0], EPSILON);
		assertArrayEquals(DOWN, HordeMeshReduction.cardAxes(4)[1], EPSILON);
		var topLeft = projection.corner(4, 0);
		var bottomLeft = projection.corner(4, 3);
		assertEquals(2, topLeft[2], EPSILON);
		assertEquals(9, topLeft[1] + (bottomLeft[1] - topLeft[1]) * 3 / 64, EPSILON);
		assertEquals(-1, topLeft[1] + (bottomLeft[1] - topLeft[1]) * 61 / 64, EPSILON);
	}

	@Test
	public void preparedTierThreeUsesAnimationUnionForRealVerticesFramesAndUv() {
		var source = source();
		var prepared = HordeMeshReduction.prepare(source, List.of(
						new HordeMeshReduction.Cube(0, 24, 0), new HordeMeshReduction.Cube(24, 24, 0)),
				List.of("body"), new int[]{0}, Identifier.parse("lobecorp:test"), false);
		var cards = prepared[3];
		assertEquals(32, cards.vertexCount());
		assertEquals(2, cards.frames());
		assertEquals(32 * 6, cards.frameVertices().length);
		assertArrayEquals(source.frameVertices(), prepared[0].frameVertices());
		double half = 160.0 / 29;
		double[] center = {1, 4, 1};
		for (int face = 0; face < NORMAL.length; face++) {
			var right = right(face);
			for (int corner = 0; corner < 4; corner++) {
				int vertex = face * 4 + corner;
				double horizontalOffset = corner == 1 || corner == 2 ? half : -half;
				double verticalOffset = corner >= 2 ? half : -half;
				for (int axis = 0; axis < 3; axis++) {
					double expected = center[axis] + right[axis] * horizontalOffset + DOWN[axis] * verticalOffset;
					assertEquals(expected, cards.vertices()[vertex * STRIDE + axis], EPSILON);
					assertEquals(NORMAL[face][axis], cards.vertices()[vertex * STRIDE + 5 + axis], EPSILON);
					assertEquals(expected, cards.frameVertices()[vertex * 6 + axis], EPSILON);
					assertEquals(NORMAL[face][axis], cards.frameVertices()[vertex * 6 + 3 + axis], EPSILON);
				}
				float encodedU = cards.vertices()[vertex * STRIDE + 3];
				assertEquals((face * 2 + (horizontalOffset > 0 ? 1 : 0)) / 16.0, encodedU, EPSILON);
				assertEquals(verticalOffset > 0 ? 1 : 0, cards.vertices()[vertex * STRIDE + 4], EPSILON);
			}
		}
	}

	private static double[] right(int face) {
		return new double[]{-NORMAL[face][2], 0, NORMAL[face][0]};
	}

	private static double dot(double[] left, double[] right) {
		return left[0] * right[0] + left[1] * right[1] + left[2] * right[2];
	}

	private static HordeMeshCache.Model source() {
		var vertices = new float[48 * STRIDE];
		var frames = new float[2 * 48 * 6];
		float[][] boxes = {{-2, 0, -3, 0, 5, 1}, {1, -1, 0, 4, 9, 5}};
		for (int vertex = 0; vertex < 48; vertex++) {
			int corner = vertex % 8;
			for (int axis = 0; axis < 3; axis++) {
				boolean upper = (corner & (1 << axis)) != 0;
				vertices[vertex * STRIDE + axis] = 100 + (upper ? (axis + 1) * 2 : 0);
				for (int frame = 0; frame < 2; frame++) {
					frames[(frame * 48 + vertex) * 6 + axis] = boxes[frame][axis + (upper ? 3 : 0)];
				}
			}
		}
		return new HordeMeshCache.Model(vertices, frames, 48, 2, 1);
	}
}
