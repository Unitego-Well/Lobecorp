package org.unitego.lobecorp.client.visual.text;

import org.unitego.seedoflight.client.visual.text.GlyphAttribute;
import org.unitego.seedoflight.client.visual.text.GlyphAttributeSink;
import org.unitego.seedoflight.client.visual.text.GlyphFrame;
import org.unitego.seedoflight.client.visual.text.GlyphVertices;
import org.unitego.seedoflight.client.visual.text.TextShaderComposer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.BufferUtils;
import org.joml.Matrix4f;
import net.minecraft.client.gui.font.TextRenderable;
import com.mojang.blaze3d.vertex.VertexConsumer;
import static org.mockito.Mockito.*;
import org.unitego.seedoflight.api.text.TextBlend;
import org.unitego.seedoflight.api.text.TextLayer;
import static org.junit.jupiter.api.Assertions.*;

class GlyphGpuProgramTest {
	private static String resource(String path) throws IOException {
		try (var input = GlyphGpuProgramTest.class.getResourceAsStream(path)) {
			if (input != null) return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
		try (var jar = new ZipFile(System.getProperty("lobecorp.test.clientJar")); var input = jar.getInputStream(Objects.requireNonNull(jar.getEntry(path.substring(1)), path))) {
			return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
	private static String imports(String source, HashSet<String> seen) throws IOException {
		var matcher = Pattern.compile("(?m)^\\s*#moj_import <minecraft:([^>]+)>[^\\n]*").matcher(source.replaceAll("(?m)^#version[^\\n]*", ""));
		var expanded = new StringBuilder();
		while (matcher.find()) {
			String path = matcher.group(1);
			matcher.appendReplacement(expanded, Matcher.quoteReplacement(seen.add(path) ? imports(resource("/assets/minecraft/shaders/include/" + path), seen) : ""));
		}
		return matcher.appendTail(expanded).toString();
	}
	private static int compile(int type, String source, String defines) throws IOException {
		int shader = GL33C.glCreateShader(type);
		GL33C.glShaderSource(shader, "#version 330\n" + defines + "\n" + imports(source, new HashSet<>()));
		GL33C.glCompileShader(shader);
		assertEquals(GL33C.GL_TRUE, GL33C.glGetShaderi(shader, GL33C.GL_COMPILE_STATUS), GL33C.glGetShaderInfoLog(shader));
		return shader;
	}
	@Tag("external-runtime")
	@Test @EnabledIfSystemProperty(named = "lobecorp.test.offscreenText", matches = "true")
	void linksWorldAndGuiVariantsOnActualDriver() throws IOException {
		assertTrue(GLFW.glfwInit());
		GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
		long window = GLFW.glfwCreateWindow(32, 32, "字体着色器验证", 0, 0);
		assertNotEquals(0L, window);
		try {
			GLFW.glfwMakeContextCurrent(window); GL.createCapabilities();
			String root = "/assets/seed_of_light/shaders/";
			var stack = List.of(new TextLayer.Shader(Identifier.parse("seed_of_light:gradient"), 0, TextBlend.SCREEN, 0.8F));
			var body = resource(root + "text/gradient.glsl");
			var fragment = TextShaderComposer.compose(resource(root + "core/text_stack.fsh"), stack, id -> body);
			var wave = resource(root + "text/wave.glsl");
			var vertex = TextShaderComposer.composeVertex(resource(root + "core/text_stack.vsh"), stack, id -> wave);
			for (String defines : List.of("", "#define LIT_FOG\n#define INTENSITY\n#define LC_OUTLINE 16711935")) {
				int program = GL33C.glCreateProgram();
				int vert = compile(GL33C.GL_VERTEX_SHADER, vertex, defines), frag = compile(GL33C.GL_FRAGMENT_SHADER, fragment, defines);
				GL33C.glAttachShader(program, vert); GL33C.glAttachShader(program, frag); GL33C.glLinkProgram(program);
				assertEquals(GL33C.GL_TRUE, GL33C.glGetProgrami(program, GL33C.GL_LINK_STATUS), GL33C.glGetProgramInfoLog(program));
				GL33C.glDeleteProgram(program); GL33C.glDeleteShader(vert); GL33C.glDeleteShader(frag);
			}
			checkAtlasPixels(root);
		} finally { GL.setCapabilities(null); GLFW.glfwDestroyWindow(window); GLFW.glfwTerminate(); }
	}

	private static void checkAtlasPixels(String root) throws IOException {
		int program = GL33C.glCreateProgram();
		int vertex = compile(GL33C.GL_VERTEX_SHADER, resource(root + "core/text_stack.vsh"), "#define LC_OUTLINE 255");
		var dissolve = resource("/assets/lobecorp/shaders/text/cinematic_dissolve.glsl");
		var fragmentSource = TextShaderComposer.surface(resource(root + "core/text_stack.fsh"), List.of(new TextLayer.Shader(Identifier.parse("lobecorp:cinematic_dissolve"), 0)), id -> dissolve);
		int fragment = compile(GL33C.GL_FRAGMENT_SHADER, fragmentSource, "#define LC_OUTLINE 255");
		GL33C.glAttachShader(program, vertex); GL33C.glAttachShader(program, fragment); GL33C.glLinkProgram(program);
		assertEquals(1, GL33C.glGetProgrami(program, GL33C.GL_LINK_STATUS));
		GL33C.glUseProgram(program);
		var buffers = new ArrayList<Integer>();
		int binding = 0;
		for (String block : List.of("Projection", "DynamicTransforms", "Globals")) {
			int index = GL33C.glGetUniformBlockIndex(program, block);
			if (index == -1) continue;
			int size = GL33C.glGetActiveUniformBlocki(program, index, GL33C.GL_UNIFORM_BLOCK_DATA_SIZE);
			var bytes = BufferUtils.createByteBuffer(size);
			if (!block.equals("Globals")) for (int diag = 0; diag < 4; diag++) bytes.putFloat(diag * 20, 1);
			if (block.equals("DynamicTransforms")) for (int channel = 0; channel < 4; channel++) bytes.putFloat(64 + channel * 4, 1);
			int buffer = GL33C.glGenBuffers(); buffers.add(buffer);
			GL33C.glBindBuffer(GL33C.GL_UNIFORM_BUFFER, buffer); GL33C.glBufferData(GL33C.GL_UNIFORM_BUFFER, bytes, GL33C.GL_STATIC_DRAW);
			GL33C.glUniformBlockBinding(program, index, binding); GL33C.glBindBufferBase(GL33C.GL_UNIFORM_BUFFER, binding++, buffer);
		}
		int texture = GL33C.glGenTextures(); GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
		var texels = BufferUtils.createByteBuffer(8 * 4 * 4);
		for (int row = 0; row < 4; row++) for (int column = 0; column < 8; column++) {
			boolean ink = column == 1 && row == 1;
			texels.put((byte)(ink ? 255 : 0)).put((byte)(column >= 4 ? 255 : 0)).put((byte)0).put((byte)(ink || column >= 4 ? 255 : 0));
		}
		GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA8, 8, 4, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, texels.flip());
		GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_NEAREST);
		GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_NEAREST);
		var surface = mock(TextRenderable.class);
		doAnswer(call -> {
			VertexConsumer sink = call.getArgument(1);
			for (float shift : new float[]{0, 0.5F}) for (int corner : new int[]{0, 2, 3, 1}) {
				int x = corner & 1, y = corner >> 1;
				sink.addVertex(shift + x * 4, y * 4, 0).setColor(-1).setUv(x * 0.5F, y);
			}
			return null;
		}).when(surface).render(any(), any(), anyInt(), anyBoolean());
		var upload = new PixelVertices();
		var geometry = new GlyphVertices(surface, true, 0, 1, true);
		var pose = new Matrix4f().translation(-0.5F,-0.5F,0).scale(0.25F);
		geometry.render(pose, upload, 0, GlyphFrame.STILL, 0, 0);
		int vao = GL33C.glGenVertexArrays(); GL33C.glBindVertexArray(vao);
		int vbo = GL33C.glGenBuffers(); buffers.add(vbo); GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vbo);
		GL33C.glBufferData(GL33C.GL_ARRAY_BUFFER, upload.data, GL33C.GL_STATIC_DRAW);
		int stride = PixelVertices.STRIDE * 4;
		attribute(program, "Position", 3, stride, 0); attribute(program, "UV0", 2, stride, 12);
		GL33C.glVertexAttrib4f(GL33C.glGetAttribLocation(program,"Color"),1,1,1,1);
		for (var field : GlyphAttribute.values()) attribute(program, field.name, 4, stride, (5 + field.ordinal() * 4) * 4);
		int indices = GL33C.glGenBuffers(); buffers.add(indices); GL33C.glBindBuffer(GL33C.GL_ELEMENT_ARRAY_BUFFER, indices);
		GL33C.glBufferData(GL33C.GL_ELEMENT_ARRAY_BUFFER, new int[]{0,1,2,0,2,3,4,5,6,4,6,7}, GL33C.GL_STATIC_DRAW);
		GL33C.glViewport(0,0,32,32); GL33C.glClearColor(0,0,0,0); GL33C.glClear(GL33C.GL_COLOR_BUFFER_BIT);
		GL33C.glDrawElements(GL33C.GL_TRIANGLES, 12, GL33C.GL_UNSIGNED_INT, 0);
		assertEquals(0xff0000, pixel(14, 14), "正文");
		assertEquals(0xff0000, pixel(17, 14), "粗体重叠笔画内部不描边");
		assertEquals(0x0000ff, pixel(10, 14), "一像素外沿");
		assertEquals(0, pixel(25, 14), "不采入右侧的绿色图集单元");
		var turned = new PixelVertices();
		geometry.render(pose, turned, 0, new GlyphFrame(new Vec3(0,0,90), GlyphFrame.UNIT, 2.5F, 5, 1, 0), 2, 2);
		GL33C.glBufferData(GL33C.GL_ARRAY_BUFFER, turned.data, GL33C.GL_STATIC_DRAW);
		GL33C.glClear(GL33C.GL_COLOR_BUFFER_BIT); GL33C.glDrawElements(GL33C.GL_TRIANGLES, 12, GL33C.GL_UNSIGNED_INT, 0);
		assertEquals(0xff0000, pixel(18, 14), "显卡应绕字心旋转正文");
		assertEquals(0x0000ff, pixel(18, 10), "描边应和正文一起旋转");
		var rgba = BufferUtils.createByteBuffer(4);
		GL33C.glReadPixels(18,14,1,1,GL33C.GL_RGBA,GL33C.GL_UNSIGNED_BYTE,rgba);
		assertEquals(128, rgba.get(3) & 255, 1, "显现到一半时透明度应为一半");
		var ended = new PixelVertices();
		geometry.render(pose, ended, 0, GlyphFrame.progress(1, 1), 0, 0);
		GL33C.glBufferData(GL33C.GL_ARRAY_BUFFER, ended.data, GL33C.GL_STATIC_DRAW);
		GL33C.glClear(GL33C.GL_COLOR_BUFFER_BIT); GL33C.glDrawElements(GL33C.GL_TRIANGLES, 12, GL33C.GL_UNSIGNED_INT, 0);
		assertEquals(0, pixel(14,14), "演出字幕退场结束后不应残留笔画");
		assertEquals(GL33C.GL_NO_ERROR, GL33C.glGetError());
		GL33C.glDeleteVertexArrays(vao); GL33C.glDeleteTextures(texture); buffers.forEach(GL33C::glDeleteBuffers);
		GL33C.glDeleteProgram(program); GL33C.glDeleteShader(vertex); GL33C.glDeleteShader(fragment);
	}
	private static void attribute(int program, String name, int count, int stride, int offset) {
		int location = GL33C.glGetAttribLocation(program, name);
		if (location < 0) return;
		GL33C.glVertexAttribPointer(location, count, GL33C.GL_FLOAT, false, stride, offset); GL33C.glEnableVertexAttribArray(location);
	}
	private static int pixel(int x, int y) {
		var bytes = BufferUtils.createByteBuffer(4);
		GL33C.glReadPixels(x,y,1,1,GL33C.GL_RGBA,GL33C.GL_UNSIGNED_BYTE,bytes);
		return (bytes.get(0) & 255) << 16 | (bytes.get(1) & 255) << 8 | bytes.get(2) & 255;
	}
	private static class PixelVertices implements GlyphAttributeSink, VertexConsumer {
		static final int STRIDE = 5 + GlyphAttribute.values().length * 4;
		final float[] data = new float[STRIDE * 8];
		int offset = -STRIDE;
		@Override public VertexConsumer addVertex(float x,float y,float z) { offset += STRIDE; data[offset]=x; data[offset+1]=y; data[offset+2]=z; return this; }
		@Override public VertexConsumer setUv(float u,float v) { data[offset+3]=u; data[offset+4]=v; return this; }
		@Override public void lobecorp$glyphAttribute(GlyphAttribute field,float x,float y,float z,float w) {
			int start=offset+5+field.ordinal()*4; data[start]=x; data[start+1]=y; data[start+2]=z; data[start+3]=w;
		}
		@Override public VertexConsumer setColor(int color) { return this; }
		@Override public VertexConsumer setColor(int red,int green,int blue,int alpha) { return this; }
		@Override public VertexConsumer setUv1(int x,int y) { return this; }
		@Override public VertexConsumer setUv2(int x,int y) { return this; }
		@Override public VertexConsumer setNormal(float x,float y,float z) { return this; }
		@Override public VertexConsumer setLineWidth(float width) { return this; }
	}
}
