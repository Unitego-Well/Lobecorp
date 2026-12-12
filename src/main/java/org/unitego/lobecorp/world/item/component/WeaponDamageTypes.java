package org.unitego.lobecorp.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.util.serialization.EnumCodecUtil;

import java.util.List;
import java.util.Objects;

public record WeaponDamageTypes(List<LcDamageType> channels, Selection selection) {
	public static final Codec<WeaponDamageTypes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			EnumCodecUtil.create(LcDamageType.class).listOf().fieldOf("channels").forGetter(WeaponDamageTypes::channels),
			Selection.CODEC.fieldOf("selection").forGetter(WeaponDamageTypes::selection)
	).apply(instance, WeaponDamageTypes::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, WeaponDamageTypes> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	public WeaponDamageTypes {
		channels = List.copyOf(channels);
		Objects.requireNonNull(selection);
		if (channels.isEmpty()) {
			throw new IllegalArgumentException("武器伤害类型至少需要一项");
		}
		if (selection == Selection.FIXED && channels.size() != 1) {
			throw new IllegalArgumentException("固定伤害类型必须恰好一项");
		}
	}

	/// 随机模式每次调用只抽取一次；其余模式返回不可变的已声明通道。
	public List<LcDamageType> select(RandomSource random) {
		return switch (selection) {
			case FIXED, SIMULTANEOUS -> channels;
			case RANDOM -> List.of(channels.get(random.nextInt(channels.size())));
		};
	}

	public enum Selection {
		FIXED, SIMULTANEOUS, RANDOM;

		public static final Codec<Selection> CODEC = EnumCodecUtil.create(Selection.class);
	}
}
