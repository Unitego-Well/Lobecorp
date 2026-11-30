package org.unitego.lobecorp.client.photon.playback.section;

import com.lowdragmc.photon.client.fx.FXRuntime;
import org.unitego.lobecorp.client.photon.runtime.PhotonGeoEffect;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class SectionedEffectHandle {
	private final Supplier<FXRuntime> runtime;
	private final Supplier<PhotonGeoEffect.State> state;
	private final Runnable exit;
	private final Runnable close;

	public SectionedEffectHandle(PhotonGeoEffect effect) {
		this(effect::runtime, effect::state, () -> effect.stop(false), effect::close);
	}

	public SectionedEffectHandle(Supplier<FXRuntime> runtime, Supplier<PhotonGeoEffect.State> state,
	                             Runnable exit, Runnable close) {
		this.runtime = Objects.requireNonNull(runtime);
		this.state = Objects.requireNonNull(state);
		this.exit = Objects.requireNonNull(exit);
		this.close = Objects.requireNonNull(close);
	}

	public List<String> sectionNames() {
		return observable() ? List.copyOf(runtime.get().sections().names()) : List.of();
	}

	public @Nullable String currentSection() {
		return observable() ? runtime.get().sections().current() : null;
	}

	public int completedPasses() {
		return observable() ? runtime.get().sections().pass() : 0;
	}

	public PhotonGeoEffect.State state() {
		return state.get();
	}

	public boolean canAcceptCommands() {
		return state() == PhotonGeoEffect.State.ACTIVE;
	}

	public boolean isTrackingTail() {
		var current = state();
		return current == PhotonGeoEffect.State.EXITING || current == PhotonGeoEffect.State.DRAINING;
	}

	public boolean advance() {
		return canAcceptCommands() && runtime.get().sections().advance();
	}

	public boolean queue(String name) {
		return canAcceptCommands() && runtime.get().sections().queue(name);
	}

	public boolean jumpTo(String name) {
		return canAcceptCommands() && runtime.get().sections().jumpTo(name);
	}

	public void requestExit() {
		if (canAcceptCommands()) {
			exit.run();
		}
	}

	public void forceClose() {
		close.run();
	}

	private boolean observable() {
		return canAcceptCommands() || isTrackingTail();
	}
}
