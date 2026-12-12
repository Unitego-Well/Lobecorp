package org.unitego.lobecorp.client.visual.text;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class FlatGlyphTemplateTest {
	@Test
	void packedBoldGlyphPreservesStaticAttributesAndTransformsBothQuads() {
		assertTrue(GlyphAttribute.AVAILABLE);
		var format = GlyphVertices.FORMAT;
		int stride = format.getVertexSize();
		int position = format.getOffset(VertexFormatElement.POSITION);
		int basisX = format.getOffset(GlyphAttribute.BASIS_X.element());
		int basisY = format.getOffset(GlyphAttribute.BASIS_Y.element());
		byte[] data = new byte[stride * 8];
		new Random(712).nextBytes(data);
		var source = ByteBuffer.wrap(data).order(ByteOrder.nativeOrder());
		for (int vertex = 0; vertex < 8; vertex++) {
			int offset = vertex * stride + position;
			source.putFloat(offset, (vertex % 2) * 5 + (vertex / 4) * 0.5F);
			source.putFloat(offset + 4, ((vertex / 2) % 2) * 8);
			source.putFloat(offset + 8, 0.01F);
		}
		var template = new FlatGlyphTemplate(source);
		assertEquals(0, source.position());
		assertEquals(data.length, template.size());
		var target = ByteBuffer.allocateDirect(data.length * 2).order(ByteOrder.nativeOrder());
		for (int pass = 0; pass < 2; pass++) {
			var pose = new Matrix4f().translation(140 + pass, -28, 0).rotateZ(pass == 0 ? 0.57F : -0.35F)
					.scale(2.25F, 2.25F, 1).translate(-2.5F, -4, 0);
			var expected = ByteBuffer.wrap(data.clone()).order(ByteOrder.nativeOrder());
			template.write(target, pose);
			for (int base = 0; base < data.length; base += stride) {
				int offset = base + position;
				var point = pose.transformPosition(source.getFloat(offset), source.getFloat(offset + 4), 0.01F, new Vector3f());
				int actual = pass * data.length + offset;
				assertEquals(point.x, target.getFloat(actual), 0.00002);
				assertEquals(point.y, target.getFloat(actual + 4), 0.00002);
				expected.putFloat(offset, target.getFloat(actual)).putFloat(offset + 4, target.getFloat(actual + 4));
				expected.putFloat(base + basisX, pose.m00()).putFloat(base + basisX + 4, pose.m01());
				expected.putFloat(base + basisY, pose.m10()).putFloat(base + basisY + 4, pose.m11());
			}
			assertEquals(expected, target.slice(pass * data.length, data.length));
		}
		assertEquals(target.capacity(), target.position());
	}

	@Test
	void foreignFormatFallsBackAndPartialQuadsAreNotAccepted() {
		assertNull(FlatGlyphTemplate.bake(DefaultVertexFormat.POSITION, null, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new FlatGlyphTemplate(ByteBuffer.allocate(7)));
	}
}
