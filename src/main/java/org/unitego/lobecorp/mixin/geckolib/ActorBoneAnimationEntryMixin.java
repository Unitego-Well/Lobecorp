package org.unitego.lobecorp.mixin.geckolib;

import com.geckolib.loading.definition.animation.ActorBoneAnimationEntry;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Comparator;

@Mixin(value = ActorBoneAnimationEntry.class, remap = false)
public class ActorBoneAnimationEntryMixin {
	@ModifyReturnValue(method = "gsonDeserializer", at = @At("RETURN"))
	private static JsonDeserializer<ActorBoneAnimationEntry> lobecorp$orderKeyframes(JsonDeserializer<ActorBoneAnimationEntry> original) {
		return (json, type, context) -> original.deserialize(json.isJsonObject() ? lobecorp$ordered(json.getAsJsonObject()) : json, type, context);
	}

	@Unique
	private static JsonObject lobecorp$ordered(JsonObject track) {
		if (track.has("vector")) {
			return track;
		}
		boolean unordered = false;
		double previous = Double.NEGATIVE_INFINITY;
		for (var timestamp : track.keySet()) {
			try {
				double time = Double.parseDouble(timestamp);
				unordered |= time < previous;
				previous = time;
			} catch (NumberFormatException ignored) {
				return track;
			}
		}
		if (!unordered) {
			return track;
		}
		var ordered = new JsonObject();
		track.entrySet().stream().sorted(Comparator.comparingDouble(entry -> Double.parseDouble(entry.getKey())))
				.forEachOrdered(entry -> ordered.add(entry.getKey(), entry.getValue()));
		return ordered;
	}
}
