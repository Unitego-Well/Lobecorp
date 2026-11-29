package org.unitego.lobecorp.mixin.entity;

import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(Attributes.class)
abstract class AttributesMixin {
	@ModifyConstant(method = "<clinit>", constant = @Constant(doubleValue = 1024.0),
			slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=attribute.name.max_health"),
					to = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/ai/attributes/Attributes;MAX_HEALTH:Lnet/minecraft/core/Holder;")),
			require = 1, allow = 1)
	private static double lobecorp$maxHealthLimit(double original) {
		return 102400.0;
	}
}
