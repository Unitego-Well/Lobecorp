package org.unitego.lobecorp.animation.resource;

import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.loading.definition.geometry.Geometry;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;

public class LcGeckoResources {
	private static final Map<String, LcAnimationContent> SERVER_DERIVED = new HashMap<>();
	private static final Map<Identifier, BakedAnimations> SERVER_BAKED = new HashMap<>();

	public static LcAnimationContent serverDerived(Identifier definitionId, LcAnimationDefinition definition,
	                                              LcAnimationContent content) {
		return SERVER_DERIVED.computeIfAbsent(definitionId + "\n" + content.version(),
				_ -> {
					var derived = definition.derive(content);
					var skeleton = content.preparedSkeleton();
					var model = content.preparedModel();
					if (derived != content && skeleton != null && model != null
							&& derived.hasSameModel(content)) {
						return derived.withPrepared(skeleton, LcAnimationClip.parseAll(derived.copyAnimationDefinition()), model);
					}
					return prepareServerContent(derived);
				});
	}

	@SuppressWarnings("UnstableApiUsage")
	public static LcAnimationContent prepareServerContent(LcAnimationContent content) {
		if (content.preparedSkeleton() != null && content.preparedClips() != null && content.preparedModel() != null) {
			return content;
		}
		var json = content.copyModelDefinition();
		var geometry = Geometry.GSON.fromJson(json, Geometry.class);
		var baked = geometry.bake(content.modelId());
		return content.withPrepared(LcSkeleton.fromGeometry(geometry, json, baked),
				LcAnimationClip.parseAll(content.copyAnimationDefinition()), baked);
	}

	public static LcAnimationContent serverContent(Identifier modelId, Identifier animationId) {
		return LcAnimationResources.current().resolve(modelId, animationId);
	}

	public static LcSkeleton serverSkeleton(LcAnimationContent content) {
		return Objects.requireNonNull(content.preparedSkeleton(), "服务端骨架尚未准备");
	}

	public static LcSkeleton serverModel(Identifier modelId) {
		return LcAnimationResources.current().skeleton(modelId);
	}

	public static LcAnimationClip serverAnimation(LcAnimationContent content, String name) {
		var batch = serverAnimations(content);
		var clip = batch.clips().get(name);
		if (clip == null) {
			throw new IllegalArgumentException("服务端动画不可用：" + content.animationId() + "/" + name
					+ " " + batch.failures().getOrDefault(name, "片段不存在"));
		}

		return clip;
	}

	public static LcAnimationClip.Batch serverAnimations(LcAnimationContent content) {
		return Objects.requireNonNull(content.preparedClips(), "服务端动画片段尚未准备");
	}

	public static BakedAnimationCache serverAnimations() {
		return LcAnimationResources.current().bakedAnimations();
	}

	public static void beginServerGeneration() {
		SERVER_DERIVED.clear();
		SERVER_BAKED.clear();
	}

	public static void publishAnimation(Identifier id, LcAnimationClip.Batch batch) {
		var animations = new HashMap<String, Animation>();
		batch.clips().forEach((name, clip) -> animations.put(name, clip.animation()));
		SERVER_BAKED.put(id, new BakedAnimations(Map.copyOf(animations)));
	}

	public static void clearServer() {
		beginServerGeneration();
	}

	public static BakedAnimationCache finishServerGeneration() {
		var cache = new BakedAnimationCache(Map.copyOf(SERVER_BAKED));
		SERVER_BAKED.clear();
		return cache;
	}
}
