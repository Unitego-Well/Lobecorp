package org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.unitego.lobecorp.api.client.window.SubWindow;
import org.unitego.lobecorp.api.client.window.SubWindowOptions;
import org.unitego.lobecorp.api.client.window.SubWindowLayer;
import org.unitego.lobecorp.api.client.window.WindowRect;
import org.unitego.seedoflight.client.particle.text.TextParticleLayout;
import org.unitego.seedoflight.client.visual.text.FlatGlyphTemplate;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;
import org.unitego.lobecorp.config.client.QueenCalloutPlacement;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

final class QueenCalloutRenderer implements AutoCloseable {
	private static final int CALLOUT_ORDER = 100;
	private static final Matrix4f IDENTITY = new Matrix4f();
	private static final Vector4f WHITE = new Vector4f(1);
	private static final Vector3f ZERO = new Vector3f();
	private final Batch inside = new Batch();
	private final Batch outside = new Batch();
	private final OverflowBounds bounds = new OverflowBounds();
	private SubWindow window;
	private ByteBuffer staging;

	static SubWindowOptions area(int guiWidth, int guiHeight) {
		double border = Math.min(0.25, 112.0 / Math.max(guiWidth, guiHeight));
		int horizontal = (int) Math.ceil(guiWidth * border);
		int vertical = (int) Math.ceil(guiHeight * border);
		return SubWindowOptions.gui(-horizontal, -vertical, guiWidth + 2 * horizontal, guiHeight + 2 * vertical);
	}

	void show(SubWindowOptions area, SubWindowLayer renderer) {
		if (window == null) {
			window = SubWindow.layer(CALLOUT_ORDER, area, renderer);
		} else if (window.mode() != SubWindow.Mode.CLOSED) {
			if (area != window.options() && !area.equals(window.options())) window.configure(area);
			if (!window.isVisible()) window.setVisible(true);
		}
	}

	void hide() {
		if (window != null && window.isVisible()) {
			window.setVisible(false);
			reset();
			releaseStaging();
		}
	}

	void reset() {
		inside.reset();
		outside.reset();
		bounds.reset();
	}

	WindowRect overflow() { return bounds.region(); }

	static Line prepare(TextParticleLayout layout) {
		var glyphs = layout.glyphs();
		var draws = new ArrayList<Draw>();
		var pose = new Matrix4f();
		float top = 0;
		float bottom = 0;
		float halfWidth = 0;
		float glyphRadius = 0;
		for (int index = 0; index < glyphs.size(); index++) {
			var glyph = glyphs.get(index);
			glyphRadius = Math.max(glyphRadius, (float) glyph.radius());
			for (var mesh : glyph.meshes()) {
				float left = glyph.x() - mesh.centerX();
				float baseline = glyph.y() - mesh.centerY();
				var type = mesh.glyph().renderType(Font.DisplayMode.SEE_THROUGH);
				var template = FlatGlyphTemplate.bake(type.pipeline().getVertexFormat(), mesh.glyph(), mesh.centerX(), mesh.centerY());
				draws.add(new Draw(index, type, mesh, new Matrix4f(), glyph.x(), glyph.y(), template));
				top = Math.min(top, baseline + mesh.glyph().top());
				bottom = Math.max(bottom, baseline + mesh.glyph().bottom());
				halfWidth = Math.max(halfWidth, Math.max(left + mesh.glyph().right(), -left - mesh.glyph().left()));
			}
		}
		float lineHeight = Math.max(layout.lineHeight(), bottom - top);
		return new Line(glyphs.size(), draws, pose, lineHeight, halfWidth, glyphRadius, (top + bottom) / 2);
	}

	void add(Canvas canvas, Line line, QueenCalloutMotion motion, double age, int duration) {
		var range = QueenCalloutMotion.visible(line.count, age, duration);
		if (range.first() == range.end()) return;
		line.place(canvas, motion);
		float radius = line.glyphRadius * (float) Math.hypot(line.pose.m00(), line.pose.m01()) + 1;
		var game = canvas.game;
		for (var draw : line.draws) {
			if (draw.index >= range.first() && draw.index < range.end()) {
				draw.place(line.pose, motion.glyphRotation(age, draw.index));
				float centerX = line.pose.m00() * draw.glyphX + line.pose.m10() * draw.glyphY + line.pose.m30();
				float centerY = line.pose.m01() * draw.glyphX + line.pose.m11() * draw.glyphY + line.pose.m31();
				if (centerX + radius > 0 && centerX - radius < game.width()
						&& centerY + radius > 0 && centerY - radius < game.height()) inside.add(draw);
				if (canvas.area.equals(game) || (centerX - radius >= 0 && centerX + radius <= game.width()
						&& centerY - radius >= 0 && centerY + radius <= game.height())) continue;
				if (bounds.include(canvas, centerX, centerY, radius)) outside.add(draw);
			}
		}
	}

	void flush(RenderTarget target, WindowRect viewport, boolean overflow) {
		var batch = overflow ? outside : inside;
		if (batch.count == 0) return;
		batch.project(viewport);
		var transforms = RenderSystem.getDynamicUniforms().writeTransform(IDENTITY, WHITE, ZERO, IDENTITY);
		var indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
		for (var entry : batch.groups.entrySet()) {
			if (entry.getValue().isEmpty()) continue;
			var pipeline = entry.getKey().pipeline();
			var format = pipeline.getVertexFormat();
			var group = entry.getValue();
			int count;
			GpuBuffer buffer;
			if (group.getFirst().template != null) {
				var packed = pack(group);
				if (!packed.hasRemaining()) continue;
				count = packed.remaining() / format.getVertexSize() / 4 * 6;
				buffer = format.uploadImmediateVertexBuffer(packed);
			} else {
				var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, format);
				for (var draw : group) {
					var mesh = draw.mesh();
					mesh.glyph().render(draw.pose, vertices, 0xF000F0, true, GlyphFrame.STILL, mesh.centerX(), mesh.centerY());
				}
				try (var data = vertices.build()) {
					if (data == null) continue;
					count = data.drawState().indexCount();
					buffer = format.uploadImmediateVertexBuffer(data.vertexBuffer());
				}
			}
			var indexBuffer = indices.getBuffer(count);
			var atlas = group.getFirst().mesh().glyph().textureView();
			var encoder = RenderSystem.getDevice().createCommandEncoder();
			try (var pass = encoder.createRenderPass(() -> "Queen callouts", target.getColorTextureView(), OptionalInt.empty())) {
				pass.setPipeline(pipeline);
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("Projection", batch.projection.slice());
				pass.setUniform("DynamicTransforms", transforms);
				pass.bindTexture("Sampler0", atlas, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
				pass.setVertexBuffer(0, buffer);
				pass.setIndexBuffer(indexBuffer, indices.type());
				pass.drawIndexed(0, 0, count, 1);
			}
		}
	}

	private ByteBuffer pack(List<Draw> group) {
		int required = 0;
		for (var draw : group) required = Math.addExact(required, draw.template.size());
		if (staging == null || staging.capacity() < required) {
			releaseStaging();
			staging = MemoryUtil.memAlloc(Math.max(16384, Math.addExact(required, required / 2)));
		}
		staging.clear();
		for (var draw : group) draw.template.write(staging, draw.pose);
		return staging.flip();
	}

	private void releaseStaging() {
		if (staging != null) {
			MemoryUtil.memFree(staging);
			staging = null;
		}
	}

	@Override
	public void close() {
		if (window != null) window.close();
		releaseStaging();
		inside.close();
		outside.close();
	}

	static final class OverflowBounds {
		private int left;
		private int top;
		private int right;
		private int bottom;

		OverflowBounds() { reset(); }

		void reset() {
			left = top = Integer.MAX_VALUE;
			right = bottom = Integer.MIN_VALUE;
		}

		boolean include(Canvas canvas, float centerX, float centerY, float radius) {
			var area = canvas.area;
			var game = canvas.game;
			int minX = Math.max(area.left(), (int) Math.floor(centerX - radius));
			int maxX = Math.min(area.right(), (int) Math.ceil(centerX + radius));
			int minY = Math.max(area.top(), (int) Math.floor(centerY - radius));
			int maxY = Math.min(area.bottom(), (int) Math.ceil(centerY + radius));
			if (maxX <= minX || maxY <= minY) return false;
			if (minX >= game.left() && maxX <= game.right()) {
				if (minY >= game.top()) minY = Math.max(minY, game.bottom());
				else if (maxY <= game.bottom()) maxY = Math.min(maxY, game.top());
			} else if (minY >= game.top() && maxY <= game.bottom()) {
				if (minX >= game.left()) minX = Math.max(minX, game.right());
				else if (maxX <= game.right()) maxX = Math.min(maxX, game.left());
			}
			if (maxX <= minX || maxY <= minY) return false;
			left = Math.min(left, minX);
			top = Math.min(top, minY);
			right = Math.max(right, maxX);
			bottom = Math.max(bottom, maxY);
			return true;
		}

		WindowRect region() { return WindowRect.edges(left, top, right, bottom); }
	}

	private static final class Batch implements AutoCloseable {
		private final Map<RenderType, List<Draw>> groups = new LinkedHashMap<>();
		private GpuBuffer projection;
		private WindowRect region;
		private int count;

		void add(Draw draw) {
			groups.computeIfAbsent(draw.type, _ -> new ArrayList<>()).add(draw);
			count++;
		}

		void reset() {
			groups.values().forEach(List::clear);
			count = 0;
		}

		void project(WindowRect viewport) {
			if (viewport.equals(region)) return;
			var device = RenderSystem.getDevice();
			if (projection == null) {
				projection = device.createBuffer(() -> "Queen callout projection",
						GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16 * Float.BYTES);
			}
			try (var stack = MemoryStack.stackPush()) {
				var matrix = new Matrix4f().setOrtho(viewport.left(), viewport.right(), viewport.bottom(), viewport.top(), -100, 100);
				device.createCommandEncoder().writeToBuffer(projection.slice(), matrix.get(stack.malloc(16 * Float.BYTES)));
			}
			region = viewport;
		}

		@Override
		public void close() {
			groups.clear();
			if (projection != null) projection.close();
		}
	}

	record Canvas(WindowRect area, WindowRect game, int guiScale, QueenCalloutPlacement placement) {
		static float fit(float anchor, int start, int end, int gameExtent, float halfLine) {
			float lower = Math.max(start + halfLine, -halfLine * 0.65F);
			float upper = Math.min(end - halfLine, gameExtent + halfLine * 0.65F);
			return Math.clamp(anchor, lower, Math.max(lower, upper));
		}
	}

	record Line(int count, List<Draw> draws, Matrix4f pose, float lineHeight, float halfWidth,
	            float glyphRadius, float centerY) {
		Line instantiate() {
			var instances = new ArrayList<Draw>(draws.size());
			for (var draw : draws) {
				instances.add(new Draw(draw.index, draw.type, draw.mesh, new Matrix4f(), draw.glyphX, draw.glyphY, draw.template));
			}
			return new Line(count, instances, new Matrix4f(), lineHeight, halfWidth, glyphRadius, centerY);
		}

		void place(Canvas canvas, QueenCalloutMotion motion) {
			float tilt = motion.baseline();
			float scale = motion.height(canvas.guiScale) / lineHeight;
			float left = (float) ((motion.horizontal() + 1) * canvas.game.width() * 0.5);
			float top = (float) ((motion.vertical() + 1) * canvas.game.height() * 0.5);
			if (canvas.placement == QueenCalloutPlacement.FIT) {
				float cosine = (float) Math.cos(tilt);
				float sine = (float) Math.abs(Math.sin(tilt));
				float swing = 2 * glyphRadius * (float) Math.sin(Math.toRadians(motion.amplitude()) / 2);
				float halfX = halfWidth * cosine + lineHeight * 0.5F * sine + swing;
				float halfY = halfWidth * sine + lineHeight * 0.5F * cosine + swing;
				var area = canvas.area;
				scale = Math.min(scale, Math.min(area.width() / (2 * halfX), area.height() / (2 * halfY)));
				left = Canvas.fit(left, area.left(), area.right(), canvas.game.width(), halfX * scale);
				top = Canvas.fit(top, area.top(), area.bottom(), canvas.game.height(), halfY * scale);
			}
			pose.translation(left, top, 0).rotateZ(tilt).scale(scale, scale, 1).translate(0, -centerY, 0);
		}
	}

	record Draw(int index, RenderType type, TextParticleLayout.Surface mesh, Matrix4f pose, float glyphX, float glyphY,
	            FlatGlyphTemplate template) {
		void place(Matrix4f line, float rotation) {
			pose.set(line).translate(glyphX, glyphY, 0).rotateZ(rotation).translate(-mesh.centerX(), -mesh.centerY(), 0);
		}
	}
}
