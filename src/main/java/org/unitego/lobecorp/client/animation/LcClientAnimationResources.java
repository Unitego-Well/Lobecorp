package org.unitego.lobecorp.client.animation;

import com.geckolib.loading.definition.animation.ActorAnimations;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonParser;


import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.BakedModelCache;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.seedoflight.api.animation.player.LcPlayerRig;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.seedoflight.api.animation.resource.LcAnimationMirror;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;

import java.io.IOException;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// 本地资源包仅覆盖视觉；服务器基础内容与 GeckoLib 本地缓存分别保存。
public class LcClientAnimationResources {
	private static final String MODEL_PREFIX = "geckolib/models/";
	private static final String ANIMATION_PREFIX = "geckolib/animations/";
	private static final Map<Identifier, Optional<String>> LOCAL_MODELS = new HashMap<>();
	private static final Map<Identifier, Optional<String>> LOCAL_ANIMATIONS = new HashMap<>();
	private static final Map<LcAnimationDefinitionRef, Optional<LcAnimationContent>> LOCAL_CONTENTS = new HashMap<>();
	private static final Map<LocalContentKey, Optional<LcAnimationContent>> LOCAL_PLAYBACK_CONTENTS = new HashMap<>();
	private static final Map<String, Optional<LcAnimationMirror.Source>> MIRROR_SOURCES = new HashMap<>();
	private static final Map<String, LcAnimationContent> MIRRORED_VISUAL_CONTENT = new HashMap<>();
	private static final Map<LcClientAnimationResourceIndex.LocalClipKey,
			LcClientAnimationResourceIndex.LocalClipBatch> LOCAL_CLIP_BATCHES = new HashMap<>();
	private static final Map<Identifier, Optional<LcSkeleton>> SKELETONS = new HashMap<>();
	private static final Identifier PLAYER_MODEL = LcPlayerRig.MODEL_ID.withPath(
			MODEL_PREFIX + LcPlayerRig.MODEL_ID.getPath() + ".geo.json");
	private static final Map<String, LcClientAnimationResourceIndex.ContentPreparation> CONTENT_PREPARATIONS =
			new HashMap<>();
	private static volatile @Nullable LcClientAnimationResourceIndex index;
	private static @Nullable BakedModelCache observedModels;
	private static @Nullable BakedAnimationCache observedAnimations;
	private static long latestRequestedRevision;
	private static long lastPublishedRevision;
	private static @Nullable LcPlayerRig playerRig;
	private static boolean playerRigLoaded;

	public static BakedGeoModel model(LcAnimationContent content) {
		refresh();
		var current = index;
		if (current != null) {
			var local = current.localModels().get(content.modelId());
			return local != null ? local : Objects.requireNonNull(prepareContent(content).model());
		}

		if (localSkeleton(content) != null) {
			return Objects.requireNonNull(GeckoLibResources.getBakedModels().cache().get(content.modelId()));
		}

		return Objects.requireNonNull(prepareContent(content).model());
	}

	public static @Nullable Animation animation(LcAnimationContent content, String name) {
		refresh();
		if (mirrorSource(content).isPresent()) {
			var visual = visualContent(content);
			var clip = prepareContent(visual).clips().get(new LcClientAnimationResourceIndex.ContentClipKey(visual.version(), name));
			if (clip != null) {
				return clip.animation();
			}
			var base = prepareContent(content).clips().get(new LcClientAnimationResourceIndex.ContentClipKey(content.version(), name));
			return base == null ? null : base.animation();
		}

		var current = index;
		if (current != null) {
			var baked = current.localAnimations().get(content.animationId());
			if (baked != null) {
				var animation = baked.getAnimation(name);
				if (animation != null) {
					return animation;
				}
			}
		}

		if (localAnimation(content) != null) {
			var animation = GeckoLibResources.getBakedAnimations().getAnimation(content.animationId(), new Identifier[0], name);
			if (animation != null) {
				return animation;
			}
		}

		var prepared = prepareContent(content);
		var clip = prepared.clips().get(new LcClientAnimationResourceIndex.ContentClipKey(content.version(), name));
		return clip == null ? null : clip.animation();
	}

	public static @Nullable LcAnimationClip visualClip(LcAnimationContent content, String name) {
		refresh();
		if (mirrorSource(content).isPresent()) {
			var visual = visualContent(content);
			return prepareContent(visual).clips().get(new LcClientAnimationResourceIndex.ContentClipKey(visual.version(), name));
		}

		var current = index;
		var revision = current == null ? 0 : current.revision();
		var key = new LcClientAnimationResourceIndex.LocalClipKey(revision, content.animationId(), name);
		var prepared = current == null ? null : current.localClips().get(key);
		if (prepared != null) {
			return prepared;
		}

		return localClipBatch(revision, content).clip(name);
	}

	public static LcAnimationClip contentClip(LcAnimationContent content, String name) {
		refresh();
		var key = new LcClientAnimationResourceIndex.ContentClipKey(content.version(), name);
		var preparation = prepareContent(content);
		var preparedClip = preparation.clips().get(key);
		if (preparedClip != null) {
			return preparedClip;
		}

		var failure = preparation.failures().get(clipFailureKey(content, name));
		if (failure != null) {
			throw new IllegalStateException(failure);
		}

		throw new IllegalArgumentException("服务器动画中不存在 clip：" + content.animationId() + "/" + name);
	}

	static @Nullable LcAnimationClip preparedContentClip(LcAnimationContent content, String name) {
		return prepareContent(content).clips().get(new LcClientAnimationResourceIndex.ContentClipKey(content.version(), name));
	}

	public static @Nullable LcAnimationContent localContent(LcAnimationDefinitionRef reference) {
		refresh();
		return LOCAL_CONTENTS.computeIfAbsent(reference, LcClientAnimationResources::prepareLocalContent).orElse(null);
	}

	private static Optional<LcAnimationContent> prepareLocalContent(LcAnimationDefinitionRef reference) {
		var definition = reference.resolve();
		return readLocalContent(definition.modelId(), definition.animationId())
				.map(content -> LcGeckoResources.derived(reference, content));
	}

	public static @Nullable LcAnimationContent localPlaybackContent(Identifier definitionId, Identifier modelId, Identifier animationId) {
		refresh();
		return LOCAL_PLAYBACK_CONTENTS.computeIfAbsent(new LocalContentKey(definitionId, modelId, animationId),
				LcClientAnimationResources::prepareLocalPlayback).orElse(null);
	}

	private static Optional<LcAnimationContent> prepareLocalPlayback(LocalContentKey key) {
		try {
			var definition = LcAnimationDefinitions.find(key.definition()).orElse(null);
			var direct = readLocalContent(key.model(), key.animation());
			if (direct.isPresent()) {
				return definition != null && definition.modelId().equals(key.model()) && definition.animationId().equals(key.animation())
						? direct.map(definition::derive) : direct;
			}

			if (definition == null) {
				return Optional.empty();
			}

			return readLocalContent(definition.modelId(), definition.animationId()).map(definition::derive)
					.filter(content -> content.modelId().equals(key.model()) && content.animationId().equals(key.animation()));
		} catch (RuntimeException exception) {
			Lobecorp.LOGGER.warn("Failed to prepare local animation resources for {}", key.definition(), exception);
			return Optional.empty();
		}
	}

	private static Optional<LcAnimationContent> readLocalContent(Identifier modelId, Identifier animationId) {
		var modelFile = modelId.withPath(MODEL_PREFIX + modelId.getPath() + ".geo.json");
		var animationFile = animationId.withPath(ANIMATION_PREFIX + animationId.getPath() + ".animation.json");
		var model = LOCAL_MODELS.computeIfAbsent(modelFile, LcClientAnimationResources::read).orElse(null);
		var animation = LOCAL_ANIMATIONS.computeIfAbsent(animationFile, LcClientAnimationResources::read).orElse(null);
		if (model == null || animation == null) {
			return Optional.empty();
		}

		return Optional.of(LcAnimationContent.of(modelId, animationId, model, animation));
	}

	private record LocalContentKey(Identifier definition, Identifier model, Identifier animation) {}

	private static Optional<LcAnimationMirror.Source> mirrorSource(LcAnimationContent content) {
		return MIRROR_SOURCES.computeIfAbsent(content.version(),
				_ -> Optional.ofNullable(LcAnimationMirror.source(content.copyAnimationDefinition())));
	}

	private static LcAnimationContent visualContent(LcAnimationContent content) {
		return MIRRORED_VISUAL_CONTENT.computeIfAbsent(content.version(), _ -> {
			var source = mirrorSource(content).orElseThrow();
			var file = source.animation().withPath(ANIMATION_PREFIX + source.animation().getPath() + ".animation.json");
			var local = LOCAL_ANIMATIONS.computeIfAbsent(file, LcClientAnimationResources::read).orElse(null);
			if (local == null) {
				return content;
			}
			try {
				return LcAnimationContent.of(content.modelId(), content.animationId(), content.copyModelDefinition(),
						source.mirror().derive(JsonParser.parseString(local).getAsJsonObject(), source.clip(), source.animation()));
			} catch (RuntimeException exception) {
				Lobecorp.LOGGER.warn("Failed to prepare local mirrored animation override; using base server resource: {}", source.animation(), exception);
				return content;
			}
		});
	}

	/// 服务器内容准备按完整 version 隔离；同版本目录与 clip 只建立一次。
	///
	/// 准备失败也缓存空结果，避免每个 getter 重复解析同一份失败内容。
	public static LcClientAnimationResourceIndex.ContentPreparation prepareContent(LcAnimationContent content) {
		Objects.requireNonNull(content);
		return CONTENT_PREPARATIONS.computeIfAbsent(content.version(), _ -> {
			try {
				return LcClientAnimationResourceIndex.prepareContent(content);
			} catch (RuntimeException exception) {
				Lobecorp.LOGGER.error("Failed to prepare server animation content eagerly; lazy loading remains available: {}", content.version(), exception);
				return LcClientAnimationResourceIndex.ContentPreparation.empty(content.version());
			}
		});
	}

	public static boolean hasPreparedClip(LcAnimationContent content, String name) {
		refresh();
		var preparation = prepareContent(content);
		if ((preparation.model() == null || preparation.skeleton() == null) && localSkeleton(content) == null) {
			return false;
		}
		return preparation.clips().containsKey(new LcClientAnimationResourceIndex.ContentClipKey(content.version(), name))
				|| visualClip(content, name) != null;
	}

	public static LcSkeleton skeleton(LcAnimationContent content) {
		refresh();
		var local = localSkeleton(content);
		return local != null ? local : Objects.requireNonNull(prepareContent(content).skeleton());
	}

	private static @Nullable LcSkeleton localSkeleton(LcAnimationContent content) {
		var current = index;
		if (current != null) {
			return current.localSkeletons().get(new LcClientAnimationResourceIndex.LocalSkeletonKey(
					current.revision(), content.modelId()));
		}

		return SKELETONS.computeIfAbsent(content.modelId(), modelId -> {
			var local = localModel(content);
			var baked = GeckoLibResources.getBakedModels().cache().get(modelId);
			if (local == null || baked == null) {
				return Optional.empty();
			}

			try {
				var definition = JsonParser.parseString(local).getAsJsonObject();
				var geometry = Geometry.GSON.fromJson(definition, Geometry.class);
				return Optional.of(LcSkeleton.fromGeometry(geometry, definition, baked));
			} catch (RuntimeException invalid) {
				Lobecorp.LOGGER.warn("Ignoring local model whose skeleton could not be prepared: {}", modelId, invalid);
				return Optional.empty();
			}
		}).orElse(null);
	}

	/// 读取玩家模型随资源声明的映射与附件基准；资源代次变化时重新解析。
	public static @Nullable LcPlayerRig playerRig() {
		refresh();
		if (playerRigLoaded) {
			return playerRig;
		}

		var json = LOCAL_MODELS.computeIfAbsent(PLAYER_MODEL, LcClientAnimationResources::read).orElse(null);
		if (json != null) {
			playerRig = LcPlayerRig.parse(json);
		}
		playerRigLoaded = true;
		return playerRig;
	}

	private static @Nullable String localModel(LcAnimationContent content) {
		var file = localModelFile(content);
		return LOCAL_MODELS.computeIfAbsent(file, LcClientAnimationResources::read).orElse(null);
	}

	private static @Nullable String localAnimation(LcAnimationContent content) {
		var file = localAnimationFile(content);
		return LOCAL_ANIMATIONS.computeIfAbsent(file, LcClientAnimationResources::read).orElse(null);
	}

	private static Identifier localModelFile(LcAnimationContent content) {
		return content.modelId().withPath(MODEL_PREFIX + content.modelId().getPath() + ".geo.json");
	}

	private static Identifier localAnimationFile(LcAnimationContent content) {
		return content.animationId().withPath(ANIMATION_PREFIX + content.animationId().getPath() + ".animation.json");
	}

	private static LcClientAnimationResourceIndex.LocalClipBatch localClipBatch(long revision,
	                                                                            LcAnimationContent content) {
		var key = new LcClientAnimationResourceIndex.LocalClipKey(revision, content.animationId(), "");
		var existing = LOCAL_CLIP_BATCHES.get(key);
		if (existing != null) {
			return existing;
		}

		var json = localAnimation(content);
		if (json == null) {
			var batch = new LcClientAnimationResourceIndex.LocalClipBatch(Map.of(), Map.of("*", "本地动画文件不存在"), key);
			LOCAL_CLIP_BATCHES.put(key, batch);
			return batch;
		}

		try {
			var baked = GeckoLibResources.getBakedAnimations().cache().get(content.animationId());
			var definitions = ActorAnimations.GSON.fromJson(json, ActorAnimations.class);
			var parsed = LcClientAnimationResourceIndex.clips(definitions, baked);
			var batch = new LcClientAnimationResourceIndex.LocalClipBatch(parsed.clips(), parsed.failures(), key);
			LOCAL_CLIP_BATCHES.put(key, batch);
			if (!parsed.failures().isEmpty()) {
				Lobecorp.LOGGER.warn("Failed to parse local animation clips; falling back to the snapshot pose: {}", parsed.failures());
			}

			return batch;
		} catch (RuntimeException exception) {
			var batch = new LcClientAnimationResourceIndex.LocalClipBatch(Map.of(),
					Map.of("*", exception.getClass().getSimpleName() + ": " + exception.getMessage()), key);
			LOCAL_CLIP_BATCHES.put(key, batch);
			Lobecorp.LOGGER.warn("Failed to parse local animation file; falling back to the snapshot pose: {}", content.animationId(), exception);
			return batch;
		}
	}

	private static String clipFailureKey(LcAnimationContent content, String name) {
		return "clip:" + content.animationId() + "/" + name;
	}

	private static Optional<String> read(Identifier file) {
		var resource = Minecraft.getInstance().getResourceManager().getResource(file);
		if (resource.isEmpty()) {
			return Optional.empty();
		}

		try (var reader = resource.get().openAsReader()) {
			var text = new StringWriter();
			reader.transferTo(text);
			return Optional.of(text.toString());
		} catch (IOException exception) {
			throw new IllegalStateException(file.toString(), exception);
		}
	}

	private static void refresh() {
		var models = GeckoLibResources.getBakedModels();
		var animations = GeckoLibResources.getBakedAnimations();
		if (observedModels != models || observedAnimations != animations) {
			observedModels = models;
			observedAnimations = animations;
			index = null;
			LOCAL_MODELS.clear();
			LOCAL_CONTENTS.clear();
			LOCAL_PLAYBACK_CONTENTS.clear();
			LOCAL_ANIMATIONS.clear();
			LOCAL_CLIP_BATCHES.clear();
			MIRROR_SOURCES.clear();
			MIRRORED_VISUAL_CONTENT.clear();
			SKELETONS.clear();
			playerRig = null;
			playerRigLoaded = false;
		}
	}

	/// 发布一个已经完整建立的本地资源代次；旧代次迟到不会覆盖新代次。
	public static boolean install(LcClientAnimationResourceIndex prepared) {
		Objects.requireNonNull(prepared);
		if (prepared.revision() <= lastPublishedRevision
				|| prepared.revision() != latestRequestedRevision
				|| prepared.modelGeneration() != GeckoLibResources.getBakedModels()
				|| prepared.animationGeneration() != GeckoLibResources.getBakedAnimations()) {
			return false;
		}

		lastPublishedRevision = prepared.revision();
		index = prepared;
		observedModels = prepared.modelGeneration();
		observedAnimations = prepared.animationGeneration();
		LOCAL_MODELS.clear();
		LOCAL_CONTENTS.clear();
		LOCAL_PLAYBACK_CONTENTS.clear();
		LOCAL_ANIMATIONS.clear();
		LOCAL_CLIP_BATCHES.clear();
		SKELETONS.clear();
		MIRROR_SOURCES.clear();
		MIRRORED_VISUAL_CONTENT.clear();
		CONTENT_PREPARATIONS.values().removeIf(value -> value.model() == null || !value.failures().isEmpty());
		playerRig = null;
		playerRigLoaded = false;
		return true;
	}

	/// 当前已发布的本地资源代次，供只读诊断和测试观察。
	public static @Nullable LcClientAnimationResourceIndex currentIndex() {
		return index;
	}

	public static void adoptAnimations(BakedAnimationCache animations) {
		observedAnimations = animations;
		var current = index;
		if (current != null) {
			index = new LcClientAnimationResourceIndex(current.revision(), current.modelGeneration(), animations,
					current.localModels(), current.localAnimations(), current.localClips(),
					current.localSkeletons(), current.failures());
		}
	}

	/// 连接内容只清服务器内容缓存，不丢弃本地资源代次。
	public static void clearConnectionContent() {
		CONTENT_PREPARATIONS.clear();
		MIRROR_SOURCES.clear();
		MIRRORED_VISUAL_CONTENT.clear();
	}

	public static void clear() {
		latestRequestedRevision++;
		LOCAL_MODELS.clear();
		LOCAL_CONTENTS.clear();
		LOCAL_PLAYBACK_CONTENTS.clear();
		LOCAL_ANIMATIONS.clear();
		LOCAL_CLIP_BATCHES.clear();
		SKELETONS.clear();
		CONTENT_PREPARATIONS.clear();
		playerRig = null;
		MIRROR_SOURCES.clear();
		MIRRORED_VISUAL_CONTENT.clear();
		playerRigLoaded = false;
		index = null;
		observedModels = null;
		observedAnimations = null;
	}

	/// 登记一次新的本地资源请求；更早请求的结果随后不能发布。
	public static long beginGeneration() {
		latestRequestedRevision++;
		return latestRequestedRevision;
	}

	/// 当前最新请求代次，供准备服务核对晚到结果。
	public static long latestRequestedRevision() {
		return latestRequestedRevision;
	}
}
