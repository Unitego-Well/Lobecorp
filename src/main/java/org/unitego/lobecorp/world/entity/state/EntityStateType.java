package org.unitego.lobecorp.world.entity.state;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.function.Function;

/// 注册后的状态类型单例；默认值是空栈结果，不参与多值合并。
public record EntityStateType<T>(Identifier id, Codec<T> codec, T defaultValue, Function<List<T>, T> resolver) {
	@SuppressWarnings("unchecked")
	public T resolve(LivingEntity entity) {
		EntityStateStack<T> stack = (EntityStateStack<T>) EntityStates.stack(entity, id);
		return stack == null || stack.values().isEmpty() ? defaultValue : resolver.apply(stack.values());
	}
}
