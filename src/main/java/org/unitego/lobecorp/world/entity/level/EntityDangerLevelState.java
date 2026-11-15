package org.unitego.lobecorp.world.entity.level;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.unitego.lobecorp.api.DangerLevel;

import java.util.Optional;

public record EntityDangerLevelState(boolean initialized, Optional<DangerLevel> level) {
	public static final EntityDangerLevelState UNINITIALIZED = new EntityDangerLevelState(false, Optional.empty());
	public static final EntityDangerLevelState CLEARED = new EntityDangerLevelState(true, Optional.empty());
	public static final Codec<EntityDangerLevelState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.fieldOf("initialized").forGetter(EntityDangerLevelState::initialized),
			DangerLevel.CODEC.optionalFieldOf("level").forGetter(EntityDangerLevelState::level)
	).apply(instance, EntityDangerLevelState::new));
	public static final StreamCodec<ByteBuf, EntityDangerLevelState> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, EntityDangerLevelState::initialized,
			ByteBufCodecs.optional(DangerLevel.STREAM_CODEC), EntityDangerLevelState::level,
			EntityDangerLevelState::new);
}
