package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.FX;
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
		var timeline = source.getFxData().timeline().copy();
		getFxData().timeline().tracks().addAll(timeline.tracks());
		getFxData().timeline().markers().addAll(timeline.markers());
		getFxData().timeline().sections().addAll(timeline.sections());
		getFxData().timeline().releaseSection(timeline.releaseSection()).releaseNow(timeline.releaseNow());
	}

	public static void prepare(@Nullable FX source) {
		first = null;
		if (source != null) {
			var effect = new SpacetimeRiftEffect(source);
			effect.pending = effect.createRuntime();
			for (var object : effect.pending.fxData.objects()) {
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
		// 预热实例的时长覆盖必须在原生播放器开始之前写入。
		var timeline = runtime.fxData.timeline();
		var authored = getFxData().timeline().copy();
		timeline.sections().clear();
		timeline.sections().addAll(authored.sections());
		timeline.tracks().clear();
		timeline.tracks().addAll(authored.tracks());
		timeline.markers().clear();
		timeline.markers().addAll(authored.markers());
		timeline.releaseSection(authored.releaseSection()).releaseNow(authored.releaseNow());
		return runtime;
	}
}
