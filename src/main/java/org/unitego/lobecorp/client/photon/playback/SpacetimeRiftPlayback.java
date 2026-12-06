package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.BlockEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.data.EmissionSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.MaterialSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.CustomShaderMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.joml.Vector4f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.spawn.SpacetimeRiftRimShape;
import org.unitego.lobecorp.client.photon.playback.section.SectionedEffectHandle;
import org.unitego.lobecorp.client.photon.runtime.PhotonGeoEffect;
import org.unitego.lobecorp.mixin.photon.runtime.client.ParticleRuntimeEmissionAccessor;
import org.unitego.lobecorp.network.tc.SpacetimeRiftPayload;

import java.util.ArrayList;

/// 分段时钟驱动裂岸开度，粒子模拟和洞内动效始终按游戏刻推进。
public class SpacetimeRiftPlayback extends BlockEffectExecutor {
	protected static final Identifier RESOURCE = Lobecorp.id("prototypes/spacetime_rift");
	protected final SectionedEffectHandle sections = new SectionedEffectHandle(() -> runtime, this::sectionState,
			() -> runtime.destroy(false), () -> { if (runtime != null) runtime.destroy(true); });
	private final SpacetimeRiftPhases phases;
	private final long startedAt;
	private final Vector4f surfaceColor = new Vector4f(1);
	private ParticleEmitter surface;
	private CustomShaderMaterial material;
	private long clockBase;
	private boolean drained;

	protected SpacetimeRiftPlayback(FX definition, Level level, SpacetimeRiftPayload timing, long startedAt) {
		super(SpacetimeRiftEffect.acquire(definition), level, timing.pos());
		this.startedAt = startedAt;
		var timeline = fx.getFxData().timeline();
		var authored = SpacetimeRiftPhases.authored(timeline);
		phases = timing.usesAssetTiming() ? authored : new SpacetimeRiftPhases(timing.openTicks(), timing.holdTicks(), timing.closeTicks());
		if (!timing.usesAssetTiming()) {
			phases.configure(timeline);
		}
		setAllowMulti(true);
	}

	public static Identifier resource() {
		return RESOURCE;
	}

	public static boolean prepareFirstPlayback() {
		var definition = FXHelper.getCachedFX(RESOURCE);
		SpacetimeRiftEffect.prepare(definition);
		return definition != null;
	}

	public static void play(Level level, SpacetimeRiftPayload timing) {
		var definition = FXHelper.getFX(RESOURCE);
		if (definition == null) {
			Lobecorp.LOGGER.warn("Missing spacetime rift resource {}", RESOURCE);
			return;
		}
		new SpacetimeRiftPlayback(definition, level, timing, level.getGameTime()).start();
	}

	@Override
	public void start() {
		ParticleEmitter plane = null;
		for (var object : fx.getFxData().objects()) {
			if (!(object instanceof ParticleEmitter emitter)) {
				continue;
			}
			if (!(emitter.config.shape.getShape() instanceof SpacetimeRiftRimShape) && hasSurfaceMaterial(emitter)) {
				plane = emitter;
			}
		}
		if (plane == null) {
			Lobecorp.LOGGER.warn("Spacetime rift resource {} is missing its rift surface emitter", RESOURCE);
			return;
		}
		super.start();
		if (runtime == null) {
			return;
		}
		for (var object : runtime.fxData.objects()) {
			if (!(object instanceof ParticleEmitter emitter)) {
				continue;
			}
			if (emitter.config.shape.getShape() instanceof SpacetimeRiftRimShape) {
				configureRim(emitter);
			} else if (hasSurfaceMaterial(emitter)) {
				var state = emitter.runtime();
				state.startLifetime.set(NumberFunction.constant(0));
				state.colorOverLifetime.enable.set(false);
			}
		}
		surface = (ParticleEmitter) runtime.objects.get(plane.id());
		material = bindSurfaceMaterial();
		runtime.timelinePlayer.setClockListener(phases::jumped);
		double elapsed = Math.clamp(level.getGameTime() - startedAt, 0, phases.openingTicks());
		if (elapsed > 0) {
			runtime.timelinePlayer.tick((float) elapsed);
		}
		applyTime(elapsed);
	}

	private static boolean hasSurfaceMaterial(ParticleEmitter emitter) {
		var materials = emitter.config.renderer.getMaterials();
		return !materials.isEmpty() && materials.getFirst().getMaterial() instanceof CustomShaderMaterial;
	}

	private void configureRim(ParticleEmitter emitter) {
		var state = emitter.runtime();
		state.duration.set(Integer.MAX_VALUE);
		var authored = emitter.config.emission;
		if (authored.getBursts().isEmpty()) {
			return;
		}
		var emission = new EmissionSetting();
		emission.setEmissionMode(authored.getEmissionMode());
		emission.setEmissionRate(authored.getEmissionRate());
		emission.setDistanceRate(authored.getDistanceRate());
		emission.setBursts(phases.timeBursts(authored.getBursts()));
		((ParticleRuntimeEmissionAccessor) state).lobecorp$setEmission(emission.createRuntime());
	}

	/// 同时打开的裂缝各自更新时钟和开合速度，其他材质槽继续复用资源定义。
	private CustomShaderMaterial bindSurfaceMaterial() {
		var renderer = surface.runtime().renderer;
		var materials = new ArrayList<>(renderer.getMaterials());
		var authored = materials.getFirst();
		var instance = (CustomShaderMaterial) authored.getMaterial().copy();
		instance.setUniformValue("RiftOpeningRate", phases.openingTicks() == 0 ? 0 : (float) (26.88 / phases.openingTicks()));
		var slot = new MaterialSetting(instance).setRenderStateSource(authored.getRenderStateSource())
				.setCull(authored.isCull()).setDepthTest(authored.isDepthTest()).setDepthMask(authored.isDepthMask());
		slot.setBlend(authored.getBlendMode());
		materials.set(0, slot);
		renderer.materials.set(materials);
		return instance;
	}

	/// 用服务端结算时的开度进入释放段；粒子依旧按原生寿命收尾。
	protected void releaseAtOpeningTick(double tick) {
		if (sections.canAcceptCommands()) {
			double from = Math.clamp(tick, 0, phases.openingTicks());
			runtime.timelinePlayer.setClockListener((ignored, to) -> phases.jumped(from, to));
			applyTime(from);
			sections.requestExit();
		}
	}

	private PhotonGeoEffect.State sectionState() {
		if (runtime == null || runtime.isFinished() || !runtime.isTracked()) {
			return PhotonGeoEffect.State.FINISHED;
		}
		if (runtime.isReleasing()) {
			return PhotonGeoEffect.State.EXITING;
		}
		return runtime.isValid() ? PhotonGeoEffect.State.ACTIVE : PhotonGeoEffect.State.DRAINING;
	}

	private void applyTime(double time) {
		// 低位沿用材质的 91 刻 alpha 编码，高位只在跨越 64 刻时上传。
		long elapsed = Math.max(0, level.getGameTime() - startedAt);
		long base = elapsed & ~63L;
		if (base != clockBase) {
			clockBase = base;
			material.setUniformValue("RiftClockBase", (float) base);
		}
		updateSurface(phases.openness(time), 1 - (elapsed - base) / 91f);
	}

	protected void updateSurface(double openness, float alpha) {
		surface.setRGBAColor(surfaceColor.set((float) (0.56 * openness), 1, 1, alpha));
	}

	@Override
	public void updateFXObjectTick(IFXObject object) {
		super.updateFXObjectTick(object);
		if (runtime == null || object != runtime.root || surface == null || drained) {
			return;
		}
		applyTime(runtime.timelinePlayer.localTime());
		if (runtime.timelinePlayer.isFinished()) {
			drained = true;
			runtime.destroy(false);
		}
	}
}
