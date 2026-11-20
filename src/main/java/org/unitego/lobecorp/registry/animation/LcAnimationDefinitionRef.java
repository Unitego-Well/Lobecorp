package org.unitego.lobecorp.registry.animation;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;

import java.util.Objects;
import java.util.function.Supplier;
import com.google.common.base.Suppliers;

public final class LcAnimationDefinitionRef {
	private final Identifier id;
	private final Supplier<? extends LcAnimationDefinition> definition;
	private boolean resolving;

	public LcAnimationDefinitionRef(Identifier id, Supplier<? extends LcAnimationDefinition> definition) {
		this.id = Objects.requireNonNull(id);
		Objects.requireNonNull(definition);
		this.definition = Suppliers.memoize(() -> Objects.requireNonNull(definition.get()));
	}

	public Identifier id() {
		return id;
	}

	public synchronized LcAnimationDefinition resolve() {
		if (resolving) {
			throw new IllegalStateException("动画注册依赖循环：" + id);
		}

		resolving = true;
		try {
			return Objects.requireNonNull(definition.get());
		} finally {
			resolving = false;
		}
	}
}
