package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

public enum SpecimenState {
	WILD_ACTIVE,
	WILD_EGG_SHELL,
	DORMANT_EGG,
	CONTAINED,
	BREACHED,
	REVIVING,
	RELOCATING;

	public static final Codec<SpecimenState> CODEC = Codec.STRING.comapFlatMap(SpecimenState::decode, SpecimenState::name);

	private static DataResult<SpecimenState> decode(String name) {
		try {
			return DataResult.success(valueOf(name));
		} catch (IllegalArgumentException exception) {
			return DataResult.error(() -> "Unknown specimen state: " + name);
		}
	}
}
