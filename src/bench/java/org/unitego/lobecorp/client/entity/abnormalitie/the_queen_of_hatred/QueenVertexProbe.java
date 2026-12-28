package org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.lwjgl.system.MemoryUtil;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.QueenCalloutRenderer.Draw;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class QueenVertexProbe {
	private final List<Draw> group = new ArrayList<>();

	public void select(Map<?, ?> batches) {
		for (var item : batches.values()) {
			if (!(item instanceof List<?> draws) || draws.size() <= group.size()) continue;
			var first = (Draw) draws.getFirst();
			if (first.template() == null) continue;
			group.clear();
			for (var value : draws) group.add((Draw) value);
		}
	}

	public JsonObject compare() {
		if (group.isEmpty()) throw new AssertionError("No live extended-format glyphs for paired test");
		var format = group.getFirst().type().pipeline().getVertexFormat();
		int bytes = group.stream().mapToInt(draw -> draw.template().size()).sum();
		var target = MemoryUtil.memAlloc(bytes);
		try {
			writePacked(target);
			writeOriginal(format, target);
			long[] original = new long[41];
			long[] packed = new long[41];
			for (int pass = -20; pass < original.length; pass++) {
				boolean originalFirst = (pass & 1) == 0;
				long start = System.nanoTime();
				if (originalFirst) writeOriginal(format, null); else writePacked(target);
				long middle = System.nanoTime();
				if (originalFirst) writePacked(target); else writeOriginal(format, null);
				long end = System.nanoTime();
				if (pass >= 0) {
					original[pass] = originalFirst ? middle - start : end - middle;
					packed[pass] = originalFirst ? end - middle : middle - start;
				}
			}
			Arrays.sort(original);
			Arrays.sort(packed);
			var result = new JsonObject();
			result.addProperty("draws", group.size());
			result.addProperty("bytes", bytes);
			result.addProperty("pairs", packed.length);
			result.addProperty("originalMedianNs", original[original.length / 2]);
			result.addProperty("packedMedianNs", packed[packed.length / 2]);
			return result;
		} finally {
			MemoryUtil.memFree(target);
			group.clear();
		}
	}

	private void writePacked(ByteBuffer target) {
		target.clear();
		for (var draw : group) draw.template().write(target, draw.pose());
		target.flip();
	}

	private void writeOriginal(VertexFormat format, ByteBuffer expected) {
		var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, format);
		for (var draw : group) {
			var mesh = draw.mesh();
			mesh.glyph().render(draw.pose(), vertices, 0xF000F0, true, GlyphFrame.STILL, mesh.centerX(), mesh.centerY());
		}
		try (var data = vertices.buildOrThrow()) {
			if (expected == null) return;
			var original = data.vertexBuffer().order(ByteOrder.nativeOrder());
			if (original.remaining() != expected.remaining()) throw new AssertionError("Glyph buffer size changed");
			int position = format.getOffset(VertexFormatElement.POSITION);
			for (int offset = 0; offset < expected.limit(); offset += 4) {
				if (original.getInt(offset) == expected.getInt(offset)) continue;
				int location = offset % format.getVertexSize() - position;
				if ((location == 0 || location == 4) && Math.abs(original.getFloat(offset) - expected.getFloat(offset)) <= 0.0003F) continue;
				throw new AssertionError("Glyph vertex mismatch at byte " + offset + " in stride " + format.getVertexSize());
			}
		}
	}
}
