package org.unitego.lobecorp.client.item.equipment;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;

public record RedEyesHuntingProperty() implements ConditionalItemModelProperty {
	public static final MapCodec<RedEyesHuntingProperty> CODEC = MapCodec.unit(new RedEyesHuntingProperty());

	@Override
	public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner,
	                   int seed, ItemDisplayContext context) {
		var wearer = owner == null && context == ItemDisplayContext.GUI ? Minecraft.getInstance().player : owner;
		return wearer != null && wearer.hasEffect(EgoEquipmentEffects.RED_EYES_HUNTING);
	}

	@Override
	public MapCodec<RedEyesHuntingProperty> type() {
		return CODEC;
	}
}
