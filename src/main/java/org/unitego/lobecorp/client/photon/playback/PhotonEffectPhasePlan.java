package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.nbt.CompoundTag;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary.Definition;
import org.unitego.lobecorp.util.photon.playback.PhotonPlaybackTagUtil;
import org.unitego.lobecorp.util.photon.playback.PhotonStageTagUtil;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;

/// 片段引用编译为稳定身份，曲线输入为阶段的归一化进度。
public final class PhotonEffectPhasePlan {
	private final Map<Phase, Slot> slots;
	private final @Nullable UUID bloomTarget;

	private PhotonEffectPhasePlan(Map<Phase, Slot> slots) {
		this(slots, null);
	}

	private PhotonEffectPhasePlan(Map<Phase, Slot> slots, @Nullable UUID bloomTarget) {
		this.slots = Map.copyOf(slots);
		this.bloomTarget = bloomTarget;
	}

	public static @Nullable PhotonEffectPhasePlan compile(PhotonNamedLibrary library, Definition definition) {
		var stage = PhotonStageTagUtil.read(definition.source());
		if (stage == null) {
			return null;
		}
		var bloom = stage.getCompoundOrEmpty("bloom");
		var slots = new EnumMap<Phase, Slot>(Phase.class);
		for (var phase : Phase.values()) {
			var key = phase.name().toLowerCase(Locale.ROOT);
			if (!stage.contains(key)) {
				continue;
			}
			var id = PhotonPlaybackTagUtil.stableReference(stage, key);
			var clip = library.animations().stream().filter(candidate -> candidate.id().equals(id)).findFirst()
					.orElseThrow(() -> invalid(phase, id.toString()));
			var curve = bloom.getCompoundOrEmpty(key);
			var points = curve.getListOrEmpty("keys").compoundStream().toList();
			String parameter = null;
			if (phase != Phase.EXIT && curve.contains("parameter")) {
				var parameterId = PhotonPlaybackTagUtil.stableReference(curve, "parameter");
				parameter = definition.parameters().stream().filter(entry -> entry.id().equals(parameterId)
						&& entry.type().channels() == 1).findFirst()
						.orElseThrow(() -> new IllegalArgumentException("泛光形参不存在或不是标量。" )).name();
			}
			slots.put(phase, new Slot(clip, points.isEmpty() ? null : progress -> interpolate(points, progress), parameter));
		}
		if (!slots.containsKey(Phase.ENTER) && !slots.containsKey(Phase.LOOP)) {
			throw new IllegalArgumentException("阶段播放至少需要配置 ENTER 或 LOOP 槽位。");
		}
		return new PhotonEffectPhasePlan(slots, bloom.isEmpty() ? null : PhotonPlaybackTagUtil.stableReference(bloom, "target"));
	}

	private static double interpolate(List<CompoundTag> points, double progress) {
		var previous = points.getFirst();
		for (var next : points) {
			double end = next.getDoubleOr("time", 0);
			if (progress <= end) {
				double start = previous.getDoubleOr("time", 0);
				double weight = end == start ? 0 : (progress - start) / (end - start);
				return previous.getDoubleOr("value", 0) * (1 - weight) + next.getDoubleOr("value", 0) * weight;
			}
			previous = next;
		}
		return previous.getDoubleOr("value", 0);
	}

	public @Nullable UUID bloomTarget() {
		return bloomTarget;
	}

	public double sampleBloom(Phase phase, double time, double duration, Map<String, List<Float>> parameters,
	                          double exitBase) {
		var slot = slot(phase);
		if (slot == null || !Double.isFinite(time) || time < 0 || !Double.isFinite(duration) || duration < 0) {
			throw new IllegalArgumentException("阶段采样槽位或制作时间无效：" + phase);
		}
		double position = duration == 0 ? (time == 0 ? 0 : 1) : time / duration;
		double progress = phase == Phase.LOOP ? (duration == 0 ? 0 : (time % duration) / duration) : Math.min(1, position);
		return slot.bloom(progress, phase, exitBase, parameters);
	}

	public static PhotonEffectPhasePlan compile(PhotonNamedController.CompiledDefinition definition,
	                                            Map<Phase, String> references, Map<Phase, DoubleUnaryOperator> bloom) {
		return compile(definition.library(), references, bloom);
	}

	static PhotonEffectPhasePlan compile(PhotonNamedLibrary library, Map<Phase, String> references,
	                                     Map<Phase, DoubleUnaryOperator> bloom) {
		var slots = new EnumMap<Phase, Slot>(Phase.class);
		for (var entry : references.entrySet()) {
			String reference = entry.getValue();
			if (reference.isEmpty()) {
				continue;
			}
			var definition = library.animations().stream().filter(clip -> clip.id().toString().equals(reference)).findFirst()
					.or(() -> library.animations().stream().filter(clip -> clip.name().equals(reference)).findFirst())
					.orElseThrow(() -> invalid(entry.getKey(), reference));
			slots.put(entry.getKey(), new Slot(definition, bloom.get(entry.getKey())));
		}
		if (!slots.containsKey(Phase.ENTER) && !slots.containsKey(Phase.LOOP)) {
			throw new IllegalArgumentException("阶段播放至少需要配置 ENTER 或 LOOP 槽位。");
		}
		return new PhotonEffectPhasePlan(slots);
	}

	static IllegalArgumentException invalid(Phase phase, String reference) {
		return new IllegalArgumentException("阶段 " + phase + " 引用的片段不存在：" + reference);
	}

	public @Nullable Slot slot(Phase phase) {
		return slots.get(phase);
	}

	public enum Phase {
		ENTER, LOOP, EXIT
	}

	public static final class Slot {
		private final UUID id;
		private final String displayName;
		private final @Nullable DoubleUnaryOperator bloom;
		private final @Nullable String parameter;

		private Slot(Definition definition, @Nullable DoubleUnaryOperator bloom) {
			this(definition, bloom, null);
		}

		private Slot(Definition definition, @Nullable DoubleUnaryOperator bloom, @Nullable String parameter) {
			id = definition.id();
			displayName = definition.name();
			this.bloom = bloom;
			this.parameter = parameter;
		}

		public UUID id() {
			return id;
		}

		public String displayName() {
			return displayName;
		}

		double bloom(double progress, Phase phase, double exitBase, Map<String, List<Float>> parameters) {
			if (phase != Phase.EXIT) {
				var values = parameter == null ? null : parameters.get(parameter);
				return bloom == null ? 0 : bloom.applyAsDouble(progress) * (values == null || values.isEmpty() ? 1 : values.getFirst());
			}
			double remaining = progress == 0 ? 1 : progress == 1 ? 0
					: bloom == null ? 1 - progress : Math.clamp(bloom.applyAsDouble(progress), 0, 1);
			return exitBase * remaining;
		}
	}
}
