package org.unitego.lobecorp.animation.definition;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.pose.LcAnimationClip;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.resource.LcAnimationSource;
import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/// 资源内容的代码包装；定义可共享，回调只修改本次播放的工作数据。
public class LcAnimationDefinition {
	private static final String UNKNOWN_BEHAVIOR = "Animation behavior key is not part of this definition: ";

	private final LcAnimationSource source;
	private final LcAnimationTimeline timeline;
	private final Map<String, ToDoubleFunction<LcAnimationContext>> queries;
	private final @Nullable LcRootMotion rootMotion;
	private final @Nullable LcPlayerAnimationPolicy playerPolicy;
	private final @Nullable Identifier effectId;
	private final List<Supplier<? extends ILcAnimationBehavior>> behaviors;
	private final Map<LcAnimationBehaviorKey<?>, Integer> behaviorIndices;

	protected LcAnimationDefinition(Builder<?> builder) {
		source = builder.source.build();
		timeline = builder.timeline.build();
		queries = Map.copyOf(builder.queries);
		rootMotion = builder.rootMotion;
		playerPolicy = builder.playerPolicy;
		effectId = builder.effectId;
		behaviors = List.copyOf(builder.behaviors);
		behaviorIndices = Collections.unmodifiableMap(new IdentityHashMap<>(builder.behaviorIndices));
	}

	protected LcAnimationDefinition(LcAnimationDefinition original) {
		source = original.source;
		timeline = original.timeline;
		queries = original.queries;
		rootMotion = original.rootMotion;
		playerPolicy = original.playerPolicy;
		effectId = original.effectId;
		behaviors = original.behaviors;
		behaviorIndices = original.behaviorIndices;
	}

	public static Builder<?> wrap(Identifier modelId, Identifier animationId, String animationName) {
		return new DefaultBuilder(modelId, animationId, animationName);
	}

	public List<ILcAnimationBehavior> createBehaviors() {
		List<ILcAnimationBehavior> instances = new ArrayList<>();
		behaviors.forEach(factory -> instances.add(Objects.requireNonNull(factory.get())));
		return List.copyOf(instances);
	}

	public int behaviorIndex(LcAnimationBehaviorKey<?> key) {
		var index = behaviorIndices.get(Objects.requireNonNull(key));

		if (index == null) {
			throw new IllegalArgumentException(UNKNOWN_BEHAVIOR + key.type().getName());
		}

		return index;
	}

	public Identifier modelId() {
		return source.modelId();
	}

	public Identifier animationId() {
		return source.animationId();
	}

	public String animationName() {
		return source.animationName();
	}

	public LcAnimationTimeline timeline() {
		return timeline;
	}

	public Map<String, ToDoubleFunction<LcAnimationContext>> queries() {
		return queries;
	}

	public @Nullable LcRootMotion rootMotion() {
		return rootMotion;
	}

	public @Nullable LcPlayerAnimationPolicy playerPolicy() {
		return playerPolicy;
	}

	public @Nullable Identifier effectId() {
		return effectId;
	}

	public LcAnimationContent derive(LcAnimationContent content) {
		return source.derive(content);
	}

	public LcSkeleton skeleton(LcAnimationContent content) {
		return LcSkeleton.parse(content.modelJson());
	}

	public LcAnimationClip clip(LcAnimationContent content) {
		return LcAnimationClip.parse(content.animationJson(), animationName());
	}

	public abstract static class Builder<B extends Builder<B>> {
		private static final String DUPLICATE_BEHAVIOR = "Duplicate animation behavior key: ";

		private final LcAnimationSource.Builder source;
		private final LcAnimationTimeline.Builder timeline = LcAnimationTimeline.builder();
		private final Map<String, ToDoubleFunction<LcAnimationContext>> queries = new LinkedHashMap<>();
		private final List<Supplier<? extends ILcAnimationBehavior>> behaviors = new ArrayList<>();
		private final Map<LcAnimationBehaviorKey<?>, Integer> behaviorIndices = new IdentityHashMap<>();
		@Nullable
		private LcRootMotion rootMotion;
		@Nullable
		private LcPlayerAnimationPolicy playerPolicy;
		@Nullable
		private Identifier effectId;

		protected Builder(Identifier modelId, Identifier animationId, String animationName) {
			source = LcAnimationSource.builder(modelId, animationId, animationName);
		}

		protected abstract B self();

		public B editModel(Consumer<JsonObject> edit) {
			source.editModel(edit);
			return self();
		}

		/// 每次调用须返回独立行为实例，不共享可变播放状态；工厂不分配世界资源。
		public B behavior(Supplier<? extends ILcAnimationBehavior> factory) {
			behaviors.add(Objects.requireNonNull(factory));
			return self();
		}

		public B behavior(LcAnimationBehaviorKey<?> key) {
			Objects.requireNonNull(key);

			if (behaviorIndices.containsKey(key)) {
				throw new IllegalArgumentException(DUPLICATE_BEHAVIOR + key.type().getName());
			}

			behaviorIndices.put(key, behaviors.size());
			behaviors.add(key::create);
			return self();
		}

		public B editAnimation(Consumer<JsonObject> edit) {
			source.editAnimation(edit);
			return self();
		}

		public B query(String name, ToDoubleFunction<LcAnimationContext> query) {
			queries.put(Objects.requireNonNull(name), Objects.requireNonNull(query));
			return self();
		}

		public B at(double seconds, Consumer<LcAnimationInstance> action) {
			timeline.at(seconds, action);
			return self();
		}

		public B onTick(Consumer<LcAnimationContext> action) {
			timeline.onTick(action);
			return self();
		}

		public B onStop(Consumer<LcAnimationInstance> action) {
			timeline.onStop(action);
			return self();
		}

		public B rootMotion(LcRootMotion mapping) {
			rootMotion = mapping;
			return self();
		}

		/// 只声明玩家第三人称视觉接管，不新增实际移动或第一人称行为。
		public B playerAnimation(LcPlayerAnimationPolicy policy) {
			playerPolicy = policy;
			return self();
		}

		/// 关联客户端特效定义；客户端从既有动画快照安装，不执行服务端行为回调。
		public B effect(Identifier id) {
			effectId = id;
			return self();
		}

		public LcAnimationDefinition build() {
			return new LcAnimationDefinition(this);
		}
	}

	private static class DefaultBuilder extends Builder<DefaultBuilder> {
		private DefaultBuilder(Identifier modelId, Identifier animationId, String animationName) {
			super(modelId, animationId, animationName);
		}

		@Override
		protected DefaultBuilder self() {
			return this;
		}
	}
}
