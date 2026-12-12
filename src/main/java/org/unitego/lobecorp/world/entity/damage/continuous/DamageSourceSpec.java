package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import org.unitego.lobecorp.api.LcDamageType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record DamageSourceSpec(ResourceKey<DamageType> damageType, List<LcDamageType> channels,
                               Optional<UUID> source, boolean bypassCooldown) {
	private static final Codec<LcDamageType> CHANNEL_CODEC = Codec.STRING.xmap(LcDamageType::valueOf, LcDamageType::name);
	public static final Codec<DamageSourceSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ResourceKey.codec(Registries.DAMAGE_TYPE).fieldOf("damage_type").forGetter(DamageSourceSpec::damageType),
			CHANNEL_CODEC.listOf().fieldOf("channels").forGetter(DamageSourceSpec::channels),
			UUIDUtil.CODEC.optionalFieldOf("source").forGetter(DamageSourceSpec::source),
			Codec.BOOL.fieldOf("bypass_cooldown").forGetter(DamageSourceSpec::bypassCooldown)
	).apply(instance, DamageSourceSpec::new));

	public DamageSourceSpec {
		channels = List.copyOf(channels);
	}
}
