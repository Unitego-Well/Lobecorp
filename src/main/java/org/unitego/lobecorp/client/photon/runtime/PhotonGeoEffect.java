package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.fx.IEffectExecutor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.runtime.creation.PhotonRuntimeFactory;

import java.util.function.Supplier;

/// 一个权威表现快照拥有一个原生FX运行实例；宿主失效或世界切换时显式销毁。
public class PhotonGeoEffect implements IEffectExecutor, AutoCloseable {
	private final Level level;
	private final FXRuntime runtime;
	private final PhotonRuntimeFactory.Lease lease;
	private final Supplier<Level> currentLevel;
	private boolean closed;
	private boolean started;
	private boolean exitRequested;
	private boolean stoppedForReuse;

	public enum State {
		READY, ACTIVE, EXITING, DRAINING, FINISHED, CLOSED
	}

	public PhotonGeoEffect(FX definition, Level level) {
		this(definition, level, () -> Minecraft.getInstance().level);
	}

	PhotonGeoEffect(FX definition, Level level, Supplier<Level> currentLevel) {
		this.level = level;
		this.currentLevel = currentLevel;
		lease = PhotonRuntimeFactory.acquire(definition, level);
		runtime = lease.runtime();
	}

	@Override
	public Level getLevel() {
		return level;
	}

	public FXRuntime runtime() {
		return lease.runtime();
	}

	public void anchor(Vector3f position, Quaternionf rotation, Vector3f scale) {
		if (!canAcceptCommands()) {
			return;
		}
		runtime.root.updatePos(new Vector3f(position));
		runtime.root.updateRotation(new Quaternionf(rotation));
		runtime.root.updateScale(new Vector3f(scale));
	}

	public void start() {
		if (state() == State.READY) {
			started = true;
			lease.emit(this);
		}
	}

	/// 复用前调用：先由 stop(true) 销毁，再重新 emit 同一对象树；失败返回 false 由调用方回退新建。
	public boolean restart() {
		if (!stoppedForReuse || !hasCurrentHost()) {
			return false;
		}

		stoppedForReuse = false;
		started = false;
		start();
		return started;
	}

	public boolean isAlive() {
		return canAcceptCommands();
	}

	private boolean hasCurrentHost() {
		return !closed && currentLevel.get() == level && lease.current()
				&& (!started || runtime.getHost() == null
				|| runtime.getHost().generation() == runtime.getGenerationAtEmit());
	}

	public State state() {
		if (!hasCurrentHost()) {
			return State.CLOSED;
		}
		if (stoppedForReuse || exitRequested && !started) {
			return State.FINISHED;
		}
		if (!started) {
			return State.READY;
		}
		return classify(exitRequested, runtime.sections().isReleased(), runtime.isReleasing(),
				runtime.isFinished(), runtime.isTracked(), runtime.isValid());
	}

	static State classify(boolean exitRequested, boolean sectionReleased, boolean releasing,
	                      boolean finished, boolean tracked, boolean valid) {
		if (finished || !tracked) {
			return State.FINISHED;
		}
		if (releasing) {
			return State.EXITING;
		}
		return exitRequested || !valid ? State.DRAINING : sectionReleased ? State.EXITING : State.ACTIVE;
	}

	public boolean canAcceptCommands() {
		var state = state();
		return state == State.READY || state == State.ACTIVE;
	}

	public boolean isTrackingTail() {
		var state = state();
		return state == State.EXITING || state == State.DRAINING;
	}

	public boolean isReleasingOrDraining() {
		return isTrackingTail();
	}

	public void stop(boolean force) {
		if (!hasCurrentHost()) {
			return;
		}
		if (force) {
			var current = state();
			if (current == State.READY || current == State.ACTIVE) {
				lease.stopForReuse();
				stoppedForReuse = true;
			}
		} else if (!exitRequested && !stoppedForReuse) {
			exitRequested = true;
			runtime.destroy(false);
		}
	}

	@Override
	public void close() {
		if (closed) {
			return;
		}
		closed = true;
		try {
			lease.close(true);
		} catch (RuntimeException failure) {
			Lobecorp.LOGGER.warn("Failed to release effect lease: lease={}", lease.id(), failure);
		}
	}
}
