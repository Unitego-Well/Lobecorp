package org.unitego.lobecorp.util.photon.playback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;

import javax.annotation.Nullable;

/// 正式阶段定义随命名动画原树保存；未知版本只允许透传。
public final class PhotonStageTagUtil {

	public static final String FIELD = "lobecorp_stage_show";
	public static final int VERSION = 1;

	public static @Nullable CompoundTag read(CompoundTag definition) {
		return definition.get(FIELD) instanceof CompoundTag stage
				&& IntTag.valueOf(VERSION).equals(stage.get("version")) ? stage.copy() : null;
	}

	public static CompoundTag edit(CompoundTag definition, @Nullable CompoundTag stage) {
		if (definition.contains(FIELD) && read(definition) == null) {
			throw new IllegalArgumentException("未知版本的阶段演出不能覆盖。");
		}
		var result = definition.copy();
		if (stage == null || stage.isEmpty()) {
			result.remove(FIELD);
		} else {
			var value = stage.copy();
			if (value.contains("version") && !IntTag.valueOf(VERSION).equals(value.get("version"))) {
				throw new IllegalArgumentException("阶段演出版本不受支持。");
			}
			value.putInt("version", VERSION);
			PhotonPlaybackTagUtil.validateStage(value);
			result.put(FIELD, value);
		}
		return result;
	}
}
