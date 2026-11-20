package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.BlockEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.CustomShaderMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.joml.Vector4f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.spawn.SpacetimeRiftRimShape;
import org.unitego.lobecorp.network.tc.SpacetimeRiftPayload;

/// 分段时钟驱动裂岸开度，粒子模拟和洞内动效始终按游戏刻推进。
public class SpacetimeRiftPlayback extends BlockEffectExecutor {
	protected static final Identifier RESOURCE = Lobecorp.id("prototypes/spacetime_rift");
	private final SpacetimeRiftPayload timing;
	private final SpacetimeRiftPhases phases;
	private final long startedAt;
	private final Vector4f surfaceColor = new Vector4f(1);
	private ParticleEmitter surface;
	private CustomShaderMaterial material;
	private long clockBase;
	private boolean drained;

	protected SpacetimeRiftPlayback(FX definition, Level level, SpacetimeRiftPayload timing, long startedAt) {
		super(new FX(), level, timing.pos());
		this.timing = timing;
		this.startedAt = startedAt;
		phases = new SpacetimeRiftPhases(timing.openTicks(), timing.holdTicks(), timing.closeTicks());
		fx.setFxLocation(RESOURCE);
		fx.getFxData().objects().addAll(definition.getFxData().copy(true).objects());
		phases.configure(fx.getFxData().timeline());
		setAllowMulti(true);
	}

	public static void play(Level level, SpacetimeRiftPayload timing) {
		var definition = FXHelper.getFX(RESOURCE);
		if (definition == null) {
			Lobecorp.LOGGER.warn("缺少时空裂缝资源 {}", RESOURCE);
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
			var config = emitter.config;
			if (config.shape.getShape() instanceof SpacetimeRiftRimShape) {
				// 延续末组的实际发射间隔；关闭时由当前开度和非强制收尾共同停发。
				var bursts = config.emission.getBursts();
				if (!bursts.isEmpty()) {
					var sustain = bursts.getLast();
					sustain.cycles = 0;
					for (var burst : bursts) {
						burst.time = (int) Math.min(Integer.MAX_VALUE, Math.round(burst.time * (timing.openTicks() / 27.0)));
						if (burst != sustain) {
							burst.interval = Math.clamp(Math.round(burst.interval * (timing.openTicks() / 27.0)), 1, Integer.MAX_VALUE);
						}
					}
				}
				config.setDuration(Integer.MAX_VALUE);
			} else if (!config.renderer.getMaterials().isEmpty()
					&& config.renderer.getMaterials().getFirst().getMaterial() instanceof CustomShaderMaterial) {
				plane = emitter;
				config.setStartLifetime(NumberFunction.constant(0));
				config.colorOverLifetime.setEnable(false);
			}
		}
		if (plane == null) {
			Lobecorp.LOGGER.warn("时空裂缝资源 {} 缺少裂面发射器", RESOURCE);
			return;
		}
		super.start();
		if (runtime == null) {
			return;
		}
		surface = (ParticleEmitter) runtime.objects.get(plane.id());
		material = (CustomShaderMaterial) surface.config.renderer.getMaterials().getFirst().getMaterial();
		material.setUniformValue("RiftOpeningRate", timing.openTicks() == 0 ? 0 : 26.88f / timing.openTicks());
		runtime.timelinePlayer.setClockListener(phases::jumped);
		double elapsed = Math.clamp(level.getGameTime() - startedAt, 0L, (long) timing.openTicks());
		if (elapsed > 0) {
			runtime.timelinePlayer.tick((float) elapsed);
		}
		applyTime(elapsed);
	}

	/// 用服务端结算时的开度进入释放段；粒子依旧按原生寿命收尾。
	protected void releaseAtOpeningTick(double tick) {
		if (runtime != null && runtime.sections().release()) {
			double from = Math.clamp(tick, 0, timing.openTicks());
			runtime.timelinePlayer.setClockListener((ignored, to) -> phases.jumped(from, to));
			applyTime(from);
		}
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
