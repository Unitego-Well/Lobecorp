package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXData;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

/// 裂缝的播放定义。重载时准备首个未绑定世界的实例，后续播放按需创建。
public class SpacetimeRiftEffect extends FX {
	private static @Nullable SpacetimeRiftEffect first;
	private final FX source;
	private @Nullable FXRuntime pending;

	private SpacetimeRiftEffect(FX source) {
		this.source = source;
		setFxLocation(source.getFxLocation());
		getFxData().objects().addAll(source.getFxData().objects());
	}

	public static void prepare(@Nullable FX source) {
		first = null;
		if (source != null) {
			var effect = new SpacetimeRiftEffect(source);
			var objects = effect.getFxData().copy(false).objects();
			// 开合与释放段在认领时写入这份私有时间线；原生播放器在 emit 时读取它。
			effect.pending = new FXRuntime(new FXData(objects, effect.getFxData().timeline()));
			for (var object : objects) {
				if (object instanceof ParticleEmitter emitter) {
					emitter.runtime();
				}
			}
			first = effect;
		}
	}

	public static SpacetimeRiftEffect acquire(FX source) {
		var effect = first;
		first = null;
		return effect != null && effect.source == source ? effect : new SpacetimeRiftEffect(source);
	}

	@Override
	public @NotNull FXRuntime createRuntime() {
		var runtime = pending;
		if (runtime == null) {
			return super.createRuntime();
		}
		pending = null;
		return runtime;
	}
}
