package org.unitego.lobecorp.client.particle;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.feature.ParticleFeatureRenderer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.render.IrisRenderBridge;

import java.nio.ByteBuffer;

/// 每个四边形携带独立中心与半径，同批粒子共用一次场景深度采样路径。
public class LocalForegroundParticleState extends QuadParticleRenderState {
	/// 清道夫刀光只忽略发生点周围两格内的实体表面。
	private static final float RADIUS = 2.0F;
	/// 每行容纳256个粒子的四个32位参数，避免逐粒子创建Uniform和Draw。
	private static final int DATA_WIDTH = 1024;
	private static final RenderPipeline PIPELINE = createPipeline("local_foreground_particle", false);
	private static final RenderPipeline PIPELINE_REVERSE = createPipeline("local_foreground_particle_reverse", true);
	private final FloatArrayList centers = new FloatArrayList();
	private DynamicTexture data;

	@Override
	public PreparedBuffers prepare(ParticleFeatureRenderer.ParticleBufferCache buffer, boolean translucent) {
		this.centers.clear();
		return super.prepare(buffer, translucent);
	}

	@Override
	protected void renderRotatedQuad(VertexConsumer builder, float x, float y, float z,
	                                 float xRot, float yRot, float zRot, float wRot, float scale,
	                                 float u0, float u1, float v0, float v1, int color, int lightCoords) {
		this.centers.add(x);
		this.centers.add(y);
		this.centers.add(z);
		this.centers.add(RADIUS);
		super.renderRotatedQuad(builder, x, y, z, xRot, yRot, zRot, wRot, scale, u0, u1, v0, v1, color, lightCoords);
	}

	public void uploadCenters() {
		int rows = Math.max(1, Math.ceilDiv(this.centers.size(), DATA_WIDTH));
		if (this.data == null || this.data.getPixels().getHeight() < rows) {
			if (this.data != null) {
				this.data.close();
			}

			int height = Integer.highestOneBit(rows - 1) << 1;
			this.data = new DynamicTexture(() -> "Local foreground particle centers", new NativeImage(DATA_WIDTH, Math.max(1, height), true));
		}

		var image = this.data.getPixels();
		for (int i = 0; i < this.centers.size(); i++) {
			image.setPixelABGR(i % DATA_WIDTH, i / DATA_WIDTH, Float.floatToRawIntBits(this.centers.getFloat(i)));
		}

		// 只上传本帧使用的行；容量跨帧复用，不随粒子数量波动反复重建。
		RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.data.getTexture(), image,
				0, 0, 0, 0, DATA_WIDTH, rows, 0, 0);
	}

	@Override
	public void render(PreparedBuffers prepared, ParticleFeatureRenderer.ParticleBufferCache buffer,
	                   RenderPass pass, TextureManager textures) {
		var indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
		pass.setVertexBuffer(0, buffer.get());
		pass.setIndexBuffer(indices.getBuffer(prepared.indexCount()), indices.type());
		pass.setUniform("DynamicTransforms", prepared.dynamicTransforms());
		pass.setPipeline(IrisRenderBridge.reverseDepth() ? PIPELINE_REVERSE : PIPELINE);
		pass.bindTexture("ForegroundCenters", this.data.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
		for (var entry : prepared.layers().entrySet()) {
			var texture = textures.getTexture(entry.getKey().textureAtlasLocation());
			pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
			pass.drawIndexed(entry.getValue().vertexOffset(), 0, entry.getValue().indexCount(), 1);
		}
	}

	public void close() {
		this.clear();
		this.centers.clear();
		if (this.data != null) {
			this.data.close();
			this.data = null;
		}
	}

	private static RenderPipeline createPipeline(String name, boolean reverse) {
		return RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
				.withLocation(Lobecorp.id("pipeline/" + name))
				.withVertexShader(Lobecorp.id("core/local_foreground_particle"))
				.withFragmentShader(Lobecorp.id("core/local_foreground_particle"))
				.withSampler("ForegroundCenters").withSampler("SceneDepth")
				.withDepthStencilState(new DepthStencilState(reverse ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.LESS_THAN_OR_EQUAL, false))
				.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withCull(false)
				.build();
	}

	/// 自有环形缓冲允许帧末轮换，避免每帧覆写仍在被GPU读取的顶点存储。
	public static class FrameBuffer extends ParticleFeatureRenderer.ParticleBufferCache {
		private MappableRingBuffer ring;

		@Override
		public void write(ByteBuffer bytes) {
			if (this.ring == null || this.ring.size() < bytes.remaining()) {
				this.close();
				this.ring = new MappableRingBuffer(() -> "Local foreground vertices",
						GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, bytes.remaining());
			}

			try (var mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(this.ring.currentBuffer().slice(), false, true)) {
				mapped.data().put(bytes);
			}
		}

		@Override
		public GpuBuffer get() {
			return this.ring.currentBuffer();
		}

		public void endFrame() {
			if (this.ring != null) {
				this.ring.rotate();
			}
		}

		@Override
		public void close() {
			if (this.ring != null) {
				this.ring.close();
				this.ring = null;
			}
		}
	}
}
