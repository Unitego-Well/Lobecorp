package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Objects;

public class FacilityLinkerData {
	private static final Codec<FacilityLinkerData> SELECTION = RecordCodecBuilder.create(instance -> instance.group(
			GlobalPos.CODEC.fieldOf("position").forGetter(FacilityLinkerData::core),
			Codec.BOOL.fieldOf("door").forGetter(FacilityLinkerData::door)
	).apply(instance, FacilityLinkerData::new));
	public static final Codec<FacilityLinkerData> CODEC = Codec.either(SELECTION, GlobalPos.CODEC).xmap(
			value -> value.map(selection -> selection, FacilityLinkerData::new), Either::left);
	public static final StreamCodec<RegistryFriendlyByteBuf, FacilityLinkerData> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	private final GlobalPos core;
	private final boolean door;

	public FacilityLinkerData(GlobalPos core) {
		this(core, false);
	}

	public FacilityLinkerData(GlobalPos core, boolean door) {
		this.core = core;
		this.door = door;
	}

	public GlobalPos core() {
		return core;
	}

	public boolean door() {
		return door;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof FacilityLinkerData data && core.equals(data.core) && door == data.door;
	}

	@Override
	public int hashCode() {
		return Objects.hash(core, door);
	}
}
