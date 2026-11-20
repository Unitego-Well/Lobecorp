package org.unitego.lobecorp.mixin.geckolib.client;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.animation.state.BoneSnapshot;
import net.minecraft.util.Mth;
import org.unitego.lobecorp.client.animation.LcBoneMaskState;
import java.util.HashMap;
import com.geckolib.renderer.base.BoneSnapshots;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.unitego.lobecorp.client.animation.LcAnimationLodStateAccess;

@Mixin(AnimationProcessor.class)
public abstract class AnimationProcessorLodMixin {
	@WrapMethod(method = "createBoneSnapshots")
	private static void lobecorp$samplePose(ControllerState state, BoneSnapshots snapshots, Operation<Void> original) {
		var request = ((LcAnimationLodStateAccess) (Object) state).lobecorp$lodRequest();
		var weights = ((LcBoneMaskState) (Object) state).lobecorp$boneWeights();
		if (weights.isEmpty()) {
			if (request == null) {
				original.call(state, snapshots);
			} else {
				request.cache().apply(state, snapshots, request, original::call);
			}
			return;
		}
		var before = new HashMap<String, float[]>();
		BoneSnapshots tracked = name -> snapshots.get(name).map(bone -> {
			if (weights.getOrDefault(name, 1.0) < 1) {
				before.computeIfAbsent(name, _ -> new float[]{bone.getTranslateX(), bone.getTranslateY(), bone.getTranslateZ(),
						bone.getRotX(), bone.getRotY(), bone.getRotZ(), bone.getScaleX(), bone.getScaleY(), bone.getScaleZ()});
			}
			return bone;
		});
		if (request == null) {
			original.call(state, tracked);
		} else {
			request.cache().apply(state, tracked, request, original::call);
		}
		before.forEach((name, base) -> snapshots.get(name).ifPresent(bone ->
				lobecorp$blendContribution(bone, base, weights.get(name).floatValue())));
	}

	@Unique
	private static void lobecorp$blendContribution(BoneSnapshot bone, float[] base, float weight) {
		bone.setTranslation(Mth.lerp(weight, base[0], bone.getTranslateX()), Mth.lerp(weight, base[1], bone.getTranslateY()), Mth.lerp(weight, base[2], bone.getTranslateZ()));
		bone.setRotation(Mth.lerp(weight, base[3], bone.getRotX()), Mth.lerp(weight, base[4], bone.getRotY()), Mth.lerp(weight, base[5], bone.getRotZ()));
		bone.setScale(Mth.lerp(weight, base[6], bone.getScaleX()), Mth.lerp(weight, base[7], bone.getScaleY()), Mth.lerp(weight, base[8], bone.getScaleZ()));
	}
}
