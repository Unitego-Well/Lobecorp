package org.unitego.lobecorp.client.photon.playback.section;

import org.unitego.lobecorp.client.photon.runtime.PhotonGeoEffect;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;

public final class SectionedEffectHandle {
	private final PhotonGeoEffect effect;

	public SectionedEffectHandle(PhotonGeoEffect effect) {
		this.effect = Objects.requireNonNull(effect);
	}

	public List<String> sectionNames() {
		return observable() ? List.copyOf(effect.runtime().sections().names()) : List.of();
	}

	public @Nullable String currentSection() {
		return observable() ? effect.runtime().sections().current() : null;
	}

	public int completedPasses() {
		return observable() ? effect.runtime().sections().pass() : 0;
	}

	public PhotonGeoEffect.State state() {
		return effect.state();
	}

	public boolean canAcceptCommands() {
		return state() == PhotonGeoEffect.State.ACTIVE;
	}

	public boolean isTrackingTail() {
		return effect.isTrackingTail();
	}

	public boolean advance() {
		return canAcceptCommands() && effect.runtime().sections().advance();
	}

	public boolean queue(String name) {
		return canAcceptCommands() && effect.runtime().sections().queue(name);
	}

	public boolean jumpTo(String name) {
		return canAcceptCommands() && effect.runtime().sections().jumpTo(name);
	}

	public void requestExit() {
		effect.stop(false);
	}

	public void forceClose() {
		effect.close();
	}

	private boolean observable() {
		return canAcceptCommands() || isTrackingTail();
	}
}
