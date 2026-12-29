package org.unitego.lobecorp.animation.resource;

import com.geckolib.cache.model.BakedGeoModel;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;

/// 一次播放锁定的完整模型与动画内容，版本同时包含资源标识和原始内容。
public record LcAnimationContent(Identifier modelId, Identifier animationId, JsonObject modelDefinition,
                                 JsonObject animationDefinition, String version, @Nullable LcSkeleton preparedSkeleton,
                                 LcAnimationClip.@Nullable Batch preparedClips, @Nullable BakedGeoModel preparedModel) {

	public LcAnimationContent(Identifier modelId, Identifier animationId, String modelJson,
	                          String animationJson, String version) {
		this(modelId, animationId, JsonParser.parseString(modelJson).getAsJsonObject(),
				JsonParser.parseString(animationJson).getAsJsonObject(), version, null, null, null);
	}

	public LcAnimationContent withPrepared(LcSkeleton skeleton, LcAnimationClip.Batch clips, BakedGeoModel model) {
		return new LcAnimationContent(modelId, animationId, modelDefinition, animationDefinition, version, skeleton, clips, model);
	}

	public JsonObject copyModelDefinition() {
		return modelDefinition.deepCopy();
	}

	public JsonObject copyAnimationDefinition() {
		return animationDefinition.deepCopy();
	}

	public boolean hasSameModel(LcAnimationContent other) {
		return modelId.equals(other.modelId) && modelDefinition.equals(other.modelDefinition);
	}

	public JsonObject modelDefinition() {
		return copyModelDefinition();
	}

	public JsonObject animationDefinition() {
		return copyAnimationDefinition();
	}

	public LcAnimationContent {
		Objects.requireNonNull(modelId);
		Objects.requireNonNull(animationId);
		modelDefinition = modelDefinition.deepCopy();
		animationDefinition = animationDefinition.deepCopy();
		Objects.requireNonNull(version);
	}

	public static LcAnimationContent of(Identifier modelId, Identifier animationId, String modelJson,
	                                    String animationJson) {
		return of(modelId, animationId, JsonParser.parseString(modelJson).getAsJsonObject(),
				JsonParser.parseString(animationJson).getAsJsonObject());
	}

	public static LcAnimationContent of(Identifier modelId, Identifier animationId, JsonObject model, JsonObject animation) {
		try {
			var digest = MessageDigest.getInstance("SHA-256");
			for (var value : new String[]{modelId.toString(), animationId.toString(), model.toString(), animation.toString()}) {
				var bytes = value.getBytes(StandardCharsets.UTF_8);
				digest.update(new byte[]{(byte) (bytes.length >>> 24), (byte) (bytes.length >>> 16),
						(byte) (bytes.length >>> 8), (byte) bytes.length});
				digest.update(bytes);
			}

			return new LcAnimationContent(modelId, animationId, model, animation,
					HexFormat.of().formatHex(digest.digest()), null, null, null);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
