package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Objects;
import java.util.UUID;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public final class BorrowedToolData {
	public static final Codec<BorrowedToolData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("facility").forGetter(BorrowedToolData::facility),
			UUIDUtil.CODEC.fieldOf("specimen").forGetter(BorrowedToolData::specimen),
			NON_NEGATIVE_LONG.fieldOf("version").forGetter(BorrowedToolData::version)
	).apply(instance, BorrowedToolData::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, BorrowedToolData> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	private final UUID facility;
	private final UUID specimen;
	private final long version;

	public BorrowedToolData(UUID facility, UUID specimen, long version) {
		this.facility = facility;
		this.specimen = specimen;
		this.version = version;
	}

	public UUID facility() { return facility; }
	public UUID specimen() { return specimen; }
	public long version() { return version; }

	@Override
	public boolean equals(Object other) {
		return other instanceof BorrowedToolData data && facility.equals(data.facility)
				&& specimen.equals(data.specimen) && version == data.version;
	}

	@Override
	public int hashCode() {
		return Objects.hash(facility, specimen, version);
	}
}
