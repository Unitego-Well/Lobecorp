package org.unitego.lobecorp.client.animation;

import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.mixin.geckolib.client.GeckoLibResourcesAccessor;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;
import org.unitego.seedoflight.api.animation.player.LcPlayerRig;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;

public class LcGeckoResources {
	private static @Nullable Object generation;
	private static final Map<String, LcAnimationContent> DERIVED = new HashMap<>();

	public static LcAnimationContent derived(LcAnimationDefinitionRef reference, LcAnimationContent source) {
		var current = GeckoLibResources.getBakedAnimations();
		if (generation != current) {
			generation = current;
			DERIVED.clear();
		}

		return DERIVED.computeIfAbsent(reference.id() + "\n" + source.version(),
				_ -> reference.resolve().derive(source));
	}

	public static void installAnimations(Map<Identifier, BakedAnimations> animations) {
		var current = GeckoLibResources.getBakedAnimations();
		var entries = new HashMap<>(current.cache());
		entries.putAll(animations);
		var replacement = new BakedAnimationCache(Map.copyOf(entries));
		GeckoLibResourcesAccessor.lobecorp$animations(replacement);
		generation = replacement;
	}
	public static BakedGeoModel model(Identifier modelId) {
		return GeckoLibResources.getBakedModels().getModel(modelId);
	}

	public static @Nullable Animation animation(Identifier animationId, String name) {
		return GeckoLibResources.getBakedAnimations().getAnimation(animationId, new Identifier[0], name);
	}

	public static BakedGeoModel model(LcAnimationContent content) {
		return LcClientAnimationResources.model(content);
	}

	public static @Nullable Animation animation(LcAnimationContent content, String name) {
		return LcClientAnimationResources.animation(content, name);
	}

	public static @Nullable LcAnimationClip visualClip(LcAnimationContent content, String name) {
		return LcClientAnimationResources.visualClip(content, name);
	}

	public static LcAnimationClip contentClip(LcAnimationContent content, String name) {
		return LcClientAnimationResources.contentClip(content, name);
	}

	public static LcSkeleton skeleton(LcAnimationContent content) {
		return LcClientAnimationResources.skeleton(content);
	}

	public static @Nullable LcPlayerRig playerRig() {
		return LcClientAnimationResources.playerRig();
	}

	public static @Nullable LcAnimationContent localContent(LcAnimationDefinitionRef reference) {
		return LcClientAnimationResources.localContent(reference);
	}
}
