package org.unitego.lobecorp.api;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/// 危险等级；`id` 为显式数字标识，`levelValue` 为递增等级值，`colour` 为界面十六进制颜色。
public enum DangerLevel implements StringRepresentable {
	ZAYIN(0, 1, "zayin", "#00ff00"),
	TETH(1, 2, "teth", "#1e90ff"),
	HE(2, 3, "he", "#ffff00"),
	WAW(3, 4, "waw", "#8a2be2"),
	ALEPH(4, 5, "aleph", "#ff0000");

	public static final Codec<DangerLevel> CODEC = StringRepresentable.fromEnum(DangerLevel::values);
	public static final StreamCodec<ByteBuf, DangerLevel> STREAM_CODEC = ByteBufCodecs.idMapper(DangerLevel::byId, DangerLevel::getId);

	private final int id;
	private final int levelValue;
	private final String name;
	private final String colour;

	DangerLevel(int id, int levelValue, String name, String colour) {
		this.id = id;
		this.levelValue = levelValue;
		this.name = name;
		this.colour = colour;
	}

	public static DangerLevel byLevel(int value) {
		for (var level : values()) {
			if (level.levelValue == value) {
				return level;
			}
		}
		throw new IllegalArgumentException("Unknown danger level value: " + value);
	}

	public static DangerLevel byId(int id) {
		for (var level : values()) {
			if (level.id == id) {
				return level;
			}
		}
		throw new IllegalArgumentException("Unknown danger level id: " + id);
	}

	public int getId() {
		return id;
	}

	public int getLevelValue() {
		return levelValue;
	}

	public String getName() {
		return name;
	}

	public String getColour() {
		return colour;
	}

	public int rgb() {
		return Integer.parseInt(colour.substring(1), 16);
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
