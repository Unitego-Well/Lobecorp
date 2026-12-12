package org.unitego.lobecorp.world.entity.ordeal.indigo;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.unitego.lobecorp.util.serialization.EnumCodecUtil;
import org.unitego.lobecorp.util.serialization.EnumStreamCodecUtil.Mapping;

import java.util.List;

/// 清道夫外观变种。
public enum SweeperVariant {
	A,
	B,
	C,
	D;

	public static final Codec<SweeperVariant> CODEC = EnumCodecUtil.create(SweeperVariant.class);
	private static final List<SweeperVariant> WIRE_ORDER = List.of(A, B, C, D);
	private static final Mapping<SweeperVariant> WIRE_IDS = new Mapping<>(SweeperVariant.class, WIRE_ORDER);
	public static final StreamCodec<ByteBuf, SweeperVariant> STREAM_CODEC = WIRE_IDS.codec();

	public int wireId() {
		return WIRE_IDS.id(this);
	}

	public static SweeperVariant byStoredId(int id) {
		return WIRE_IDS.requireId(Math.floorMod(id, WIRE_ORDER.size()));
	}

	public static int variantCount() {
		return WIRE_ORDER.size();
	}

	/// 返回用于模型、动画和纹理路径的变种名称段。
	///
	/// @return 当前枚举名称的小写形式
	public String resourceName() {
		return name().toLowerCase();
	}
}
