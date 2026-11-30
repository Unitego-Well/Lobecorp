package org.unitego.lobecorp.util.photon.playback;

import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.TimelineSection;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.HashSet;
import java.util.Set;

public final class PhotonSectionContract {
	private PhotonSectionContract() {
	}

	public static String problem(Timeline timeline) {
		return problem(timeline, Set.of(), false);
	}

	public static String problem(Timeline timeline, Set<String> required, boolean requireRelease) {
		var names = new HashSet<String>();
		var starts = new HashSet<Double>();
		double last = -1;
		for (var section : timeline.sections()) {
			if (section.name().isBlank() || !names.add(section.name())) {
				return "区段名为空或重复：" + section.name();
			}
			double start = section.start();
			if (!Double.isFinite(start) || start < 0 || !starts.add(start == 0 ? 0.0 : start)) {
				return "区段起点非法或重复：" + section.name();
			}
			last = Math.max(last, start);
		}
		for (var section : timeline.sections()) {
			if (section.then() == TimelineSection.Then.GOTO && !names.contains(section.target())) {
				return "跳转区段不存在：" + section.target();
			}
		}
		var release = timeline.releaseSection();
		if (release == null ? requireRelease : !names.contains(release)) {
			return "释放区段缺失或不存在：" + release;
		}
		if (!names.containsAll(required)) {
			return "缺少必需区段：" + required.stream().filter(name -> !names.contains(name)).sorted().toList();
		}
		if (last >= 0 && !(last < timeline.getDuration())) {
			return "最后区段没有未静音的有效内容。";
		}
		return "";
	}

	public static String problem(CompoundTag source, HolderLookup.Provider provider) {
		if (!source.contains("sections") && !source.contains("release")) {
			return "";
		}
		if (source.contains("sections") && !(source.get("sections") instanceof ListTag)
				|| source.contains("release") && !(source.get("release") instanceof CompoundTag)) {
			return "区段或释放定义类型非法。";
		}
		for (var entry : source.getListOrEmpty("sections")) {
			if (!(entry instanceof CompoundTag section) || section.getDouble("start").isEmpty()) {
				return "区段定义或起点非法。";
			}
		}
		var timeline = new Timeline();
		timeline.deserializeNBT(provider, source.copy());
		return problem(timeline, Set.of(), source.contains("release"));
	}
}
