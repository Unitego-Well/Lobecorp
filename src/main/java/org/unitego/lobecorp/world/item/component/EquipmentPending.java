package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentMigrationTranslationKeys;

import java.util.List;
import java.util.function.Consumer;

public record EquipmentPending(List<String> keys) {
	public static final Codec<EquipmentPending> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.listOf().fieldOf("keys").forGetter(EquipmentPending::keys)
	).apply(instance, EquipmentPending::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentPending> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	public EquipmentPending {
		keys = List.copyOf(keys);
	}

	public void addToTooltip(Consumer<Component> tooltipAdder) {
		for (var key : keys) {
			if (key.equals(EquipmentMigrationTranslationKeys.HITSCAN_TARGET_ORDER)) {
				continue;
			}

			tooltipAdder.accept(Component.translatable(EgoEquipmentTranslationKeys.PENDING,
							Component.translatable(key))
					.withStyle(ChatFormatting.GOLD));
		}
	}
}
