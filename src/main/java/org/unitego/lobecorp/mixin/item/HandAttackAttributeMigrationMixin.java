package org.unitego.lobecorp.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Codec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance.Packed;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;

import java.util.List;
import java.util.Optional;

@Mixin(LivingEntity.class)
public class HandAttackAttributeMigrationMixin {
	@Unique
	private static final String lobecorp$ZERO_BASED_HAND_SPEED = "lobecorp:zero_based_hand_speed";

	@WrapOperation(method = "readAdditionalSaveData", slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=attributes")),
			at = @At(value = "INVOKE", ordinal = 0,
					target = "Lnet/minecraft/world/level/storage/ValueInput;read(Ljava/lang/String;Lcom/mojang/serialization/Codec;)Ljava/util/Optional;"))
	private Optional<List<Packed>> lobecorp$rebaseSavedHandSpeed(ValueInput input, String key, Codec<List<Packed>> codec,
	                                                             Operation<Optional<List<Packed>>> original) {
		var attributes = original.call(input, key, codec);
		if (attributes.isEmpty() || input.getBooleanOr(lobecorp$ZERO_BASED_HAND_SPEED, false)) {
			return attributes;
		}

		var main = HandAttackAttributeUtil.speedAttribute(InteractionHand.MAIN_HAND).value();
		var off = HandAttackAttributeUtil.speedAttribute(InteractionHand.OFF_HAND).value();
		return attributes.map(entries -> entries.stream().map(entry -> {
			var attribute = entry.attribute().value();
			return attribute == main || attribute == off
					? new Packed(entry.attribute(), entry.baseValue() - 1.0, entry.modifiers()) : entry;
		}).toList());
	}

	@Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
	private void lobecorp$saveHandSpeedBaseline(ValueOutput output, CallbackInfo callback) {
		output.putBoolean(lobecorp$ZERO_BASED_HAND_SPEED, true);
	}
}
