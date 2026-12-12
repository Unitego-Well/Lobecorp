package org.unitego.lobecorp.animation.resource;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class LcAnimationSource {
	private final Identifier modelId;
	private final Identifier animationId;
	private final String animationName;
	private final List<Consumer<JsonObject>> modelEdits;
	private final List<Consumer<JsonObject>> animationEdits;

	protected LcAnimationSource(Builder builder) {
		modelId = builder.modelId;
		animationId = builder.animationId;
		animationName = builder.animationName;
		modelEdits = List.copyOf(builder.modelEdits);
		animationEdits = List.copyOf(builder.animationEdits);
	}

	public static Builder builder(Identifier modelId, Identifier animationId, String animationName) {
		return new Builder(modelId, animationId, animationName);
	}

	public Identifier modelId() {
		return modelId;
	}

	public Identifier animationId() {
		return animationId;
	}

	public String animationName() {
		return animationName;
	}

	public LcAnimationContent derive(LcAnimationContent source) {
		if (modelEdits.isEmpty() && animationEdits.isEmpty()
				&& modelId.equals(source.modelId()) && animationId.equals(source.animationId())) {
			return source;
		}

		var model = source.copyModelDefinition();
		var animation = source.copyAnimationDefinition();
		modelEdits.forEach(edit -> edit.accept(model));
		animationEdits.forEach(edit -> edit.accept(animation));
		return LcAnimationContent.of(modelId, animationId, model.toString(), animation.toString());
	}

	public static class Builder {
		private final Identifier modelId;
		private final Identifier animationId;
		private final String animationName;
		private final List<Consumer<JsonObject>> modelEdits = new ArrayList<>();
		private final List<Consumer<JsonObject>> animationEdits = new ArrayList<>();

		protected Builder(Identifier modelId, Identifier animationId, String animationName) {
			this.modelId = Objects.requireNonNull(modelId);
			this.animationId = Objects.requireNonNull(animationId);
			this.animationName = Objects.requireNonNull(animationName);
		}

		public Builder editModel(Consumer<JsonObject> edit) {
			modelEdits.add(Objects.requireNonNull(edit));
			return this;
		}

		public Builder editAnimation(Consumer<JsonObject> edit) {
			animationEdits.add(Objects.requireNonNull(edit));
			return this;
		}

		public LcAnimationSource build() {
			return new LcAnimationSource(this);
		}
	}
}
