package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class FacilityLinkerData {
	public static final Codec<FacilityLinkerData> CODEC = GlobalPos.CODEC.xmap(FacilityLinkerData::new, FacilityLinkerData::core);
	public static final StreamCodec<RegistryFriendlyByteBuf, FacilityLinkerData> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	private final GlobalPos core;

	public FacilityLinkerData(GlobalPos core) {
		this.core = core;
	}

	public GlobalPos core() {
		return core;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof FacilityLinkerData data && core.equals(data.core);
	}

	@Override
	public int hashCode() {
		return core.hashCode();
	}
}
