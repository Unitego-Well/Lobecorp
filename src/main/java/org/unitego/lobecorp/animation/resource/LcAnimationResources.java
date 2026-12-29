package org.unitego.lobecorp.animation.resource;

import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.BiFunction;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.resource.ListenerKey;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;

/// 仓库归本次服务端资源集所有；活动播放保留已解析内容，不随重载切换版本。
public class LcAnimationResources extends SimplePreparableReloadListener<LcAnimationResources.Prepared> {
	public static final ListenerKey<LcAnimationResources> KEY = ListenerKey.create(Lobecorp.id("animation_resources"));
	public static final String MODEL_DIRECTORY = "geckolib/models";
	public static final String ANIMATION_DIRECTORY = "geckolib/animations";
	private static final FileToIdConverter MODELS = new FileToIdConverter(MODEL_DIRECTORY, ".geo.json");
	private static final FileToIdConverter ANIMATIONS = new FileToIdConverter(ANIMATION_DIRECTORY, ".animation.json");
	private static volatile @Nullable LcAnimationResources current;
	private final Map<String, LcAnimationContent> contents = new LinkedHashMap<>();
	private Map<Identifier, JsonObject> models = Map.of();
	private Map<Identifier, JsonObject> animations = Map.of();
	private Map<Identifier, LcSkeleton> skeletons = Map.of();
	private Map<Identifier, BakedGeoModel> bakedModels = Map.of();
	private Map<Identifier, LcAnimationClip.Batch> clips = Map.of();
	private BakedAnimationCache bakedAnimations = new BakedAnimationCache(Map.of());

	public BakedAnimationCache bakedAnimations() {
		return bakedAnimations;
	}

	public static LcAnimationResources current() {
		var resources = current;
		if (resources == null) {
			throw new IllegalStateException("服务端动画资源尚未完成加载");
		}

		return resources;
	}

	private static <T> Map<Identifier, JsonObject> read(ResourceManager manager, FileToIdConverter converter,
	                                                  Map<Identifier, T> prepared, BiFunction<Identifier, JsonObject, T> parser) {
		Map<Identifier, JsonObject> values = new LinkedHashMap<>();
		for (var entry : converter.listMatchingResources(manager).entrySet()) {
			try (var reader = entry.getValue().openAsReader()) {
				var json = JsonParser.parseReader(reader).getAsJsonObject();
				var id = converter.fileToId(entry.getKey());
				prepared.put(id, parser.apply(id, json));
				values.put(id, json);
			} catch (IOException | RuntimeException exception) {
				throw new IllegalStateException(entry.getKey().toString(), exception);
			}
		}

		return Map.copyOf(values);
	}

	public LcAnimationContent resolve(Identifier modelId, Identifier animationId) {
		var model = models.get(modelId);
		if (model == null) {
			throw new NoSuchElementException(modelId.toString());
		}
		var animation = animations.get(animationId);
		if (animation == null) {
			throw new NoSuchElementException(animationId.toString());
		}

		return contents.computeIfAbsent(modelId + "\n" + animationId, _ -> {
			var content = LcAnimationContent.of(modelId, animationId, model, animation);
			return content.withPrepared(skeletons.get(modelId), clips.get(animationId), bakedModels.get(modelId));
		});
	}

	public String model(Identifier modelId) {
		var model = models.get(modelId);
		if (model == null) {
			throw new NoSuchElementException(modelId.toString());
		}

		return model.toString();
	}

	public LcSkeleton skeleton(Identifier modelId) {
		var skeleton = skeletons.get(modelId);
		if (skeleton == null) {
			throw new NoSuchElementException(modelId.toString());
		}
		return skeleton;
	}

	@Override
	@SuppressWarnings("UnstableApiUsage")
	protected Prepared prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<Identifier, LcSkeleton> skeletons = new LinkedHashMap<>();
		Map<Identifier, BakedGeoModel> bakedModels = new LinkedHashMap<>();
		Map<Identifier, LcAnimationClip.Batch> clips = new LinkedHashMap<>();
		var modelText = read(manager, MODELS, skeletons, (id, json) -> {
			var geometry = Geometry.GSON.fromJson(json, Geometry.class);
			var baked = geometry.bake(id);
			bakedModels.put(id, baked);
			return LcSkeleton.fromGeometry(geometry, json, baked);
		});
		var animationText = read(manager, ANIMATIONS, clips, (_, json) -> LcAnimationClip.parseAll(json));
		return new Prepared(modelText, animationText, Map.copyOf(skeletons), Map.copyOf(clips), Map.copyOf(bakedModels));
	}

	@Override
	protected void apply(Prepared prepared, ResourceManager manager, ProfilerFiller profiler) {
		var generation = new LcAnimationResources();
		generation.models = prepared.models();
		generation.animations = prepared.animations();
		generation.skeletons = prepared.skeletons();
		generation.bakedModels = prepared.bakedModels();
		generation.clips = prepared.clips();
		LcGeckoResources.beginServerGeneration();
		generation.clips.forEach(LcGeckoResources::publishAnimation);
		LcAnimationDefinitions.prepareDerived(generation);
		generation.bakedAnimations = LcGeckoResources.finishServerGeneration();
		current = generation;
	}

	public static void clear() {
		current = null;
		LcGeckoResources.clearServer();
	}

	public record Prepared(Map<Identifier, JsonObject> models, Map<Identifier, JsonObject> animations,
	                       Map<Identifier, LcSkeleton> skeletons, Map<Identifier, LcAnimationClip.Batch> clips,
	                       Map<Identifier, BakedGeoModel> bakedModels) {
	}
}
