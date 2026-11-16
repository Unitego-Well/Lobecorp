package org.unitego.lobecorp.animation.definition;

import java.util.Objects;
import java.util.function.Supplier;

/// 键对象标识定义中的一个行为槽位；同类型的不同行为使用不同键，工厂只在创建播放实例时执行。
public class LcAnimationBehaviorKey<T extends ILcAnimationBehavior> {
	private final Class<T> type;
	private final Supplier<? extends T> factory;

	public LcAnimationBehaviorKey(Class<T> type, Supplier<? extends T> factory) {
		this.type = Objects.requireNonNull(type);
		this.factory = Objects.requireNonNull(factory);
	}

	public Class<T> type() {
		return type;
	}

	public T create() {
		return type.cast(Objects.requireNonNull(factory.get()));
	}
}
