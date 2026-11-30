package org.unitego.lobecorp.client.photon.runtime;

import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.FXInstanceObject;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.spawn.PhotonChildSpawner;
import org.unitego.lobecorp.client.photon.runtime.creation.PhotonRuntimeFactory;
import org.unitego.lobecorp.config.photon.playback.PhotonSpawnConfig;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.TheQueenOfHatredAnimationDefinitions;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorProjectGuardUtil;

import java.util.HashSet;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/// 只预热本模组声明的旧技能资源，不在女皇出现时创建持有世界的整棵运行树。
public class QueenBeamResourcePreparation {
	private static final boolean ENABLED = !"false".equals(System.getProperty("lobecorp.photon.prewarmBeam", "true"));
	// 失败后最多每秒重试一次，避免维护入口每帧重复加载和刷日志。
	private static final long RETRY_DELAY_NANOS = 1_000_000_000L;
	private static final PreparationGate GATE = new PreparationGate();
	private static String failure = "";
	private enum Outcome { SUCCESS, MISSING, FAILED }
	private static final Map<Identifier, Outcome> outcomes = new LinkedHashMap<>();
	private static Set<Identifier> dependencies = Set.of();
	private static List<Identifier> cachedEffects = List.of();
	private static long cachedEffectsRevision = Long.MIN_VALUE;
	private static PhotonRuntimeFactory.Mode cachedEffectsMode;
	private static PreparationStamp cachedPreparationStamp;

	private static List<Identifier> effects() {
		long revision = PhotonOwnedEffectResources.resourceRevision();
		var mode = PhotonRuntimeFactory.mode();
		if (revision == cachedEffectsRevision && mode == cachedEffectsMode) {
			return cachedEffects;
		}
		var candidates = List.of(TheQueenOfHatredAnimationDefinitions.LASER,
						TheQueenOfHatredAnimationDefinitions.LASER_PHASE_TWO,
						TheQueenOfHatredAnimationDefinitions.STAR_BEAM,
						TheQueenOfHatredAnimationDefinitions.STAR_BEAM_PHASE_TWO);
		var effectIds = new LinkedHashSet<Identifier>();
		boolean complete = true;
		for (var id : candidates) {
			var definition = LcAnimationDefinitions.resolve(id);
			var effectId = definition == null ? null : definition.effectId();
			if (effectId == null) {
				complete = false;
				continue;
			}
			effectIds.add(effectId);
		}
		if (QueenBeamMesh.MODE.layers > 0) {
			effectIds.add(QueenBeamMesh.EFFECT);
		}
		var next = List.copyOf(effectIds);
		if (complete) {
			cachedEffects = next;
			cachedEffectsRevision = revision;
			cachedEffectsMode = mode;
		}
		return next;
	}

	public static void register() {
		if (ENABLED) {
			FXHelper.keepPreloaded(effects());
		}
	}

	public static CompletableFuture<Void> preload() {
		return ENABLED ? FXHelper.preload(effects()) : CompletableFuture.completedFuture(null);
	}

	static boolean claim() {
		return ENABLED && GATE.claim();
	}

	static void reset() {
		GATE.reset();
		outcomes.clear();
		failure = "";
	}

	public static void prepare() {
		if (!ENABLED) {
			return;
		}
		var resources = effects();
		var stamp = preparationStamp(resources);
		long now = System.nanoTime();
		if (!GATE.begin(stamp, now)) {
			return;
		}
		failure = "";
		var visited = new HashSet<Identifier>();
		try {
			if (resources.isEmpty()) {
				throw new IllegalStateException("技能资源定义尚未登记");
			}
			for (var id : resources) {
				try {
					prepare(id, visited);
				} catch (RuntimeException invalid) {
					failure = invalid.toString();
					Lobecorp.LOGGER.warn("技能静态资源准备失败：{}", id, invalid);
				}
			}
			if (failure.isEmpty() && outcomes.values().stream().allMatch(outcome -> outcome == Outcome.SUCCESS)) {
				GATE.complete(stamp);
			}
		} catch (RuntimeException invalid) {
			failure = invalid.toString();
			if (invalid instanceof UnsupportedEffect) {
				throw invalid;
			}
			GATE.fail(stamp, now + RETRY_DELAY_NANOS);
			Lobecorp.LOGGER.warn("技能静态资源准备失败，未建立预热运行树", invalid);
		} finally {
			dependencies = Set.copyOf(visited);
		}
	}

	public static boolean invalidate(Set<Identifier> changed) {
		if (!ENABLED || Collections.disjoint(changed, dependencies) && Collections.disjoint(changed, effects())) {
			return false;
		}
		GATE.fail(preparationStamp(effects()), System.nanoTime());
		return true;
	}

	/// 只读判断是否存在已到期或待重试的技能资源；无失败时返回 false。
	public static boolean retryDue(long now) {
		return ENABLED && GATE.retryDue(now);
	}

	private static void prepare(Identifier id, Set<Identifier> visited) {
		if (!visited.add(id) || outcomes.containsKey(id)) {
			return;
		}
		try {
		FX fx = FXHelper.getFX(id);
		if (fx == null) {
			outcomes.put(id, Outcome.MISSING);
			failure = "技能资源不可用：" + id;
			return;
		}
		for (var object : fx.getFxData().objects()) {
			if (object instanceof PhotonChildSpawner child && child.config.source == PhotonSpawnConfig.Source.FX
					&& child.config.fxLocation != null) {
				prepare(child.config.fxLocation, visited);
			} else if (object instanceof FXInstanceObject instance && instance.getFx() != null) {
				prepare(instance.getFx(), visited);
			}
		}
		if (PhotonRuntimeFactory.mode() != PhotonRuntimeFactory.Mode.NATIVE) {
			PhotonRuntimeFactory.prepare(fx);
		}
		outcomes.put(id, Outcome.SUCCESS);
		} catch (RuntimeException invalid) {
			outcomes.put(id, Outcome.FAILED);
			failure = invalid.toString();
			Lobecorp.LOGGER.warn("技能静态资源准备失败：{}", id, invalid);
		}
	}

	private static String preparationStamp(List<Identifier> resources) {
		long revision = PhotonOwnedEffectResources.resourceRevision();
		var mode = PhotonRuntimeFactory.mode();
		var device = PhotonOwnedEffectAssets.deviceIdentity();
		var cached = cachedPreparationStamp;
		if (cached != null && cached.revision() == revision && cached.mode() == mode
				&& cached.device().equals(device) && cached.resources().equals(resources)) {
			return cached.value();
		}
		var value = device + ":" + revision + ":" + mode + ":" + resources;
		cachedPreparationStamp = new PreparationStamp(revision, mode, device, List.copyOf(resources), value);
		return value;
	}

	public static boolean ready() {
		return !ENABLED || failure.isEmpty() && GATE.ready(preparationStamp(effects()));
	}

	public static String failure() {
		return failure;
	}

	public static class PreparationGate {
		private boolean claimed;
		private String attempted = "";
		private String completed = "";
		private long lastAttempt;

		boolean claim() {
			if (claimed) {
				return false;
			}
			claimed = true;
			return true;
		}

		void reset() {
			claimed = false;
			attempted = "";
			completed = "";
		}

		public boolean begin(String stamp, long now) {
			if (completed.equals(stamp) || attempted.equals(stamp) && now - lastAttempt < RETRY_DELAY_NANOS) {
				return false;
			}
			attempted = stamp;
			lastAttempt = now;
			completed = "";
			return true;
		}

		public void complete(String stamp) {
			completed = stamp;
		}

		public boolean ready(String stamp) {
			return completed.equals(stamp);
		}

		public void fail(String stamp, long dueAt) {
			attempted = stamp;
			lastAttempt = dueAt - RETRY_DELAY_NANOS;
			completed = "";
		}

		public boolean retryDue(long now) {
			return completed.isEmpty() && !attempted.isEmpty() && now >= lastAttempt + RETRY_DELAY_NANOS;
		}
	}

	private record PreparationStamp(long revision, PhotonRuntimeFactory.Mode mode, String device,
	                                List<Identifier> resources, String value) {
	}

	static final class UnsupportedEffect extends IllegalArgumentException {
		UnsupportedEffect(String source) {
			super("技能特效含有运行时不支持的数据：" + source);
		}
	}
}
