package org.unitego.lobecorp.registry.animation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.definition.LcMirroredAnimationDefinition;
import org.unitego.lobecorp.animation.resource.LcAnimationResources;
import org.unitego.lobecorp.animation.resource.LcGeckoResources;
import org.unitego.seedoflight.api.animation.resource.LcAnimationMirror;

/// 仅保存代码定义的延迟入口；世界、资源版本和播放状态不存放在此处。
public class LcAnimationDefinitions {
	private static final String DUPLICATE_DEFINITION = "Duplicate code animation definition: ";
	private static final String UNKNOWN_DEFINITION = "Unknown code animation definition: ";
	private static final Map<Identifier, LcAnimationDefinitionRef> DEFINITIONS = new LinkedHashMap<>();
	private static final List<LcAnimationDefinitionRef> DERIVED = new ArrayList<>();

	public static LcAnimationDefinitionRef register(Identifier id, Supplier<? extends LcAnimationDefinition> definition) {
		var reference = new LcAnimationDefinitionRef(id, definition);

		if (DEFINITIONS.putIfAbsent(id, reference) != null) {
			throw new IllegalArgumentException(DUPLICATE_DEFINITION + id);
		}

		return reference;
	}

	public static LcAnimationDefinition resolve(LcAnimationDefinitionRef reference) {
		return reference.resolve();
	}

	public static Optional<LcAnimationDefinition> find(Identifier id) {
		return Optional.ofNullable(DEFINITIONS.get(id)).map(LcAnimationDefinitionRef::resolve);
	}

	public static LcAnimationDefinitionRef registerMirrored(Identifier id, LcAnimationDefinitionRef original,
	                                                       LcAnimationMirror mirror) {
		Objects.requireNonNull(mirror);
		if (DEFINITIONS.get(original.id()) != original) {
			throw new IllegalArgumentException("镜像源动画尚未注册：" + original.id());
		}

		var reference = register(id,
				() -> new LcMirroredAnimationDefinition(id, original.resolve(), mirror));
		DERIVED.add(reference);
		return reference;
	}

	public static void prepareDerived(LcAnimationResources resources) {
		for (var reference : DERIVED) {
			if (reference.resolve() instanceof LcMirroredAnimationDefinition mirrored) {
				try {
					var content = LcGeckoResources.serverDerived(reference.id(), mirrored,
							resources.resolve(mirrored.modelId(), mirrored.animationId()));
					LcGeckoResources.serverAnimation(content, mirrored.animationName());
					LcGeckoResources.publishAnimation(content.animationId(), LcGeckoResources.serverAnimations(content));
				} catch (RuntimeException exception) {
					Lobecorp.LOGGER.error("Failed to prepare mirrored animation: {}", reference.id(), exception);
				}
			}
		}
	}

	public static List<LcAnimationDefinitionRef> mirrored() {
		return List.copyOf(DERIVED);
	}

	public static LcAnimationDefinition resolve(Identifier id) {
		var definition = DEFINITIONS.get(id);

		if (definition == null) {
			throw new IllegalArgumentException(UNKNOWN_DEFINITION + id);
		}

		return definition.resolve();
	}
}
