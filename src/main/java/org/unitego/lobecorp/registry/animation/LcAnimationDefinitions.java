package org.unitego.lobecorp.registry.animation;

import com.google.common.base.Suppliers;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.definition.LcMirroredAnimationDefinition;
import org.unitego.lobecorp.animation.resource.LcAnimationMirror;
import org.unitego.lobecorp.animation.resource.LcAnimationResources;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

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

	public static LcAnimationDefinitionRef registerMirrored(Identifier id, LcAnimationDefinitionRef original,
	                                                       LcAnimationMirror mirror) {
		Objects.requireNonNull(mirror);
		if (DEFINITIONS.get(original.id()) != original) {
			throw new IllegalArgumentException("镜像源动画尚未注册：" + original.id());
		}

		var reference = register(id,
				Suppliers.memoize(() -> new LcMirroredAnimationDefinition(id, original.resolve(), mirror)));
		DERIVED.add(reference);
		return reference;
	}

	public static void prepareDerived(LcAnimationResources resources) {
		for (var reference : DERIVED) {
			if (reference.resolve() instanceof LcMirroredAnimationDefinition mirrored) {
				mirrored.derive(resources.resolve(mirrored.modelId(), mirrored.animationId()));
			}
		}
	}

	public static LcAnimationDefinition resolve(Identifier id) {
		var definition = DEFINITIONS.get(id);

		if (definition == null) {
			throw new IllegalArgumentException(UNKNOWN_DEFINITION + id);
		}

		return definition.resolve();
	}
}
