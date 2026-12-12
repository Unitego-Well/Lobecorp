package org.unitego.lobecorp.client.encounter.midnightcleanup;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.horde.HordeCloudRim;
import org.unitego.lobecorp.client.horde.HordeIrisShadows;
import org.unitego.lobecorp.config.client.HordeVisualConfig;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter;

import java.nio.ByteBuffer;
import java.util.OptionalInt;

/// A2方向天空；普通路径在天空后绘制，光影路径在世界阶段末仅合成远平面像素。
public class MidnightCleanupSky {
	private static final int PARAMETER_BYTES = 96;
	/// 天空前沿和遭遇内持续包络由MidnightCleanupAtmosphere共同提供。
	private static final RenderPipeline SKY = RenderPipeline.builder()
			.withLocation(Lobecorp.id("pipeline/horde_red_sky"))
			.withVertexShader(MidnightCleanupEncounter.SKY_SHADER)
			.withFragmentShader(MidnightCleanupEncounter.SKY_SHADER)
			.withUniform("SkyParameters", UniformType.UNIFORM_BUFFER).withSampler("SkyDepth")
			.withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES).withCull(false)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build();
	private static final Matrix4f frameInverse = new Matrix4f();
	private static GpuBuffer parameters;
	private static ByteBuffer memory;
	private static boolean prepared, failed;
	private static ClientLevel frameLevel;
	private static Atmosphere frameAtmosphere;
	private static DimensionType.Skybox frameSkybox = DimensionType.Skybox.NONE;

	/// 复用现有资源准备节奏，不在首次非零强度的绘制调用中编译或分配。
	public static void prepare() {
		if (prepared || failed || !HordeVisualConfig.ENABLED.get()
				|| MidnightCleanupDisplay.instances().stream().noneMatch(event -> event.ready && !event.failed)) {
			return;
		}

		try {
			var device = RenderSystem.getDevice();
			if (!device.precompilePipeline(SKY).isValid()) {
				throw new IllegalStateException("天空管线编译失败");
			}
			parameters = device.createBuffer(() -> "Horde directional sky parameters",
					GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, PARAMETER_BYTES);
			memory = MemoryUtil.memAlloc(PARAMETER_BYTES);
			prepared = true;
			HordeCloudRim.prepare();
			MidnightCleanupAtmosphere.prepare();
		} catch (RuntimeException failure) {
			failed = true;
			Lobecorp.LOGGER.error("Disabling Midnight Cleanup sky effects for this generation; other event effects remain active", failure);
		}
	}

	/// AfterLevel前原版会清空天空状态；在提取阶段冻结本帧天空和云的共同参数。
	public static void extract(ExtractLevelRenderStateEvent event) {
		if (HordeIrisShadows.shadowPass()) {
			return;
		}

		frameLevel = event.getLevel();
		frameSkybox = event.getRenderState().skyRenderState.skybox;
		frameAtmosphere = null;
		if (!HordeVisualConfig.ENABLED.get() || frameSkybox == DimensionType.Skybox.NONE
				|| frameSkybox == DimensionType.Skybox.END) {
			return;
		}

		float partial = Minecraft.getInstance().isPaused() ? 0 : event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		frameAtmosphere = atmosphere(partial);
		if (frameAtmosphere == null) {
			return;
		}

		event.getCamera().getViewRotationProjectionMatrix(frameInverse).invert();
		int original = event.getRenderState().cloudColor;
		int tint = original & 0xFF000000 | MidnightCleanupEncounter.CLOUD_TINT;
		float blend = (float) (MidnightCleanupEncounter.CLOUD_BLEND * frameAtmosphere.strength() * frameAtmosphere.coverage() / MidnightCleanupEncounter.MAXIMUM_OPACITY);
		event.getRenderState().cloudColor = ARGB.srgbLerp(blend, original, tint);
	}

	/// 只协调事件影响中的空气远雾，不改流体、特殊状态雾或距离参数。
	public static void fog(ViewportEvent.ComputeFogColor event) {
		var minecraft = Minecraft.getInstance();
		var camera = event.getCamera();
		var level = minecraft.level;
		if (level == null || !HordeVisualConfig.ENABLED.get() || HordeIrisShadows.shadowPass()
				|| level.dimensionType().skybox() != DimensionType.Skybox.OVERWORLD
				|| camera.getFluidInCamera() != FogType.NONE && camera.getFluidInCamera() != FogType.ATMOSPHERIC
				|| minecraft.gui.getBossOverlay().shouldCreateWorldFog()
				|| camera.entity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
			return;
		}

		float partial = minecraft.isPaused() ? 0 : (float) event.getPartialTick();
		var atmosphere = atmosphere(partial);
		if (atmosphere == null) {
			return;
		}

		float blend = (float) (atmosphere.strength() * atmosphere.coverage() / MidnightCleanupEncounter.MAXIMUM_OPACITY);
		event.setRed(event.getRed() + (MidnightCleanupEncounter.FOG_RED - event.getRed()) * blend);
		event.setGreen(event.getGreen() + (MidnightCleanupEncounter.FOG_GREEN - event.getGreen()) * blend);
		event.setBlue(event.getBlue() + (MidnightCleanupEncounter.FOG_BLUE - event.getBlue()) * blend);
	}

	public static boolean cloudRimActive() {
		return prepared && HordeVisualConfig.ENABLED.get() && frameLevel == Minecraft.getInstance().level
				&& frameAtmosphere != null && frameAtmosphere.strength() > 0 && HordeCloudRim.ready()
				&& !HordeIrisShadows.shadowPass();
	}

	/// 由云pass创建前的hook调用，坐标取自本次原版云网格，不重新计算天空时间。
	public static boolean prepareCloudRim(int cellX, int cellZ) {
		if (!cloudRimActive()) {
			return false;
		}

		try {
			HordeCloudRim.upload(frameAtmosphere.direction(), frameAtmosphere.strength() * frameAtmosphere.coverage(),
					frameAtmosphere.time(), cellX, cellZ);
			return true;
		} catch (RuntimeException exception) {
			HordeCloudRim.clear();
			Lobecorp.LOGGER.error("Disabling the event cloud rim for this generation; regular clouds will still render", exception);
			return false;
		}
	}

	public static void drawCloudRim(RenderPass pass, int baseVertex, int firstIndex, int indexCount, int instanceCount) {
		try {
			HordeCloudRim.draw(pass, baseVertex, firstIndex, indexCount, instanceCount);
		} catch (RuntimeException exception) {
			HordeCloudRim.clear();
			Lobecorp.LOGGER.error("Disabling the event cloud rim for this generation; regular clouds will still render", exception);
		}
	}

	public static void draw(RenderLevelStageEvent event, boolean shaderPass) {
		var minecraft = Minecraft.getInstance();
		var level = minecraft.level;
		var camera = minecraft.gameRenderer.getMainCamera();
		var skybox = frameSkybox;
		if (!prepared || !HordeVisualConfig.ENABLED.get() || level == null || frameLevel != level || !camera.isInitialized()
				|| HordeIrisShadows.shadowPass() || shaderPass != HordeIrisShadows.active()
				|| skybox == DimensionType.Skybox.NONE || skybox == DimensionType.Skybox.END) {
			return;
		}

		var atmosphere = frameAtmosphere;
		if (atmosphere == null) {
			return;
		}

		var target = minecraft.getMainRenderTarget();
		var color = target.getColorTextureView();
		var depth = target.getDepthTextureView();
		if (color == null || depth == null) {
			return;
		}

		memory.clear();
		frameInverse.get(memory);
		memory.position(64);
		memory.putFloat((float) atmosphere.direction().x).putFloat(0).putFloat((float) atmosphere.direction().z)
				.putFloat(atmosphere.strength());
		memory.putFloat(atmosphere.time()).putFloat(HordeIrisShadows.reverseDepth() ? 1 : 0)
				.putFloat(shaderPass ? 1 : 0).putFloat(atmosphere.coverage()).flip();
		var encoder = RenderSystem.getDevice().createCommandEncoder();
		encoder.writeToBuffer(parameters.slice(), memory);
		try (var pass = encoder.createRenderPass(() -> "Horde directional crimson sky", color, OptionalInt.empty())) {
			HordeIrisShadows.setNativePipeline(pass, SKY);
			pass.setViewport(0, 0, target.width, target.height);
			pass.setUniform("SkyParameters", parameters.slice());
			pass.bindTexture("SkyDepth", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
			pass.draw(0, 3);
		}
	}

	private static Atmosphere atmosphere(float partial) {
		var sky = MidnightCleanupAtmosphere.sky(partial);
		return sky == null ? null : new Atmosphere(sky.direction(), (float) (MidnightCleanupEncounter.MAXIMUM_OPACITY * sky.strength()),
				sky.time(), sky.coverage());
	}

	public static void clear() {
		MidnightCleanupAtmosphere.clear();
		HordeCloudRim.clear();
		if (parameters != null) {
			parameters.close();
			parameters = null;
		}
		if (memory != null) {
			MemoryUtil.memFree(memory);
			memory = null;
		}
		prepared = false;
		failed = false;
		frameLevel = null;
		frameAtmosphere = null;
		frameSkybox = DimensionType.Skybox.NONE;
	}

	private record Atmosphere(Vec3 direction, float strength, float time, float coverage) {
	}
}
