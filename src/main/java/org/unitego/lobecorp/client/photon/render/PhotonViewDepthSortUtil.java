package org.unitego.lobecorp.client.photon.render;

import com.lowdragmc.photon.client.gameobject.emitter.Emitter;
import com.lowdragmc.photon.client.gameobject.emitter.data.RendererSetting;
import com.lowdragmc.photon.client.render.PhotonCameraUtils;
import com.lowdragmc.photon.client.render.PhotonDrawOrder;
import com.lowdragmc.photon.client.render.PhotonWorldRenderState.DrawJob;
import net.minecraft.client.Camera;
import org.joml.Vector3f;

import java.util.*;

public class PhotonViewDepthSortUtil {
	/// 标记只属于当前绘制项身份，帧结束清理，避免值相同的其他发射器被误标记。
	private static final Map<DrawJob, Float> VIEW_DEPTHS = new IdentityHashMap<>();

	public static void clearFrame() {
		VIEW_DEPTHS.clear();
	}

	public static void mark(List<DrawJob> jobs, int start, Camera camera, Emitter emitter, RendererSetting.Runtime renderer) {
		if (start == jobs.size() || !((PhotonViewDepthSortAccess) renderer).lobecorp$isViewDepthSortEnabled()) {
			return;
		}

		float depth = new Vector3f(emitter.transform().position()).sub(PhotonCameraUtils.facingEye(camera)).dot(camera.forwardVector());

		for (int index = start; index < jobs.size(); index++) {
			VIEW_DEPTHS.put(jobs.get(index), depth);
		}
	}

	/// 保持默认绘制项所在的槽位，只重排相同 Order 中启用新模式的项。
	public static void reorder(List<DrawJob> jobs) {
		if (VIEW_DEPTHS.isEmpty() || jobs.size() < 2) {
			return;
		}

		int start = 0;

		while (start < jobs.size()) {
			int end = start + 1;

			while (end < jobs.size() && sameOrder(jobs.get(start).order(), jobs.get(end).order())) {
				end++;
			}

			List<Integer> slots = new ArrayList<>();
			List<DrawJob> selected = new ArrayList<>();

			for (int index = start; index < end; index++) {
				DrawJob job = jobs.get(index);

				if (VIEW_DEPTHS.containsKey(job)) {
					slots.add(index);
					selected.add(job);
				}
			}

			selected.sort(Comparator.comparingDouble(PhotonViewDepthSortUtil::depth).reversed());

			for (int index = 0; index < slots.size(); index++) {
				jobs.set(slots.get(index), selected.get(index));
			}

			start = end;
		}
	}

	private static boolean sameOrder(PhotonDrawOrder first, PhotonDrawOrder second) {
		if (first.sortingLayer() != second.sortingLayer() || first.orderInLayer() != second.orderInLayer()
				|| first.groups().size() != second.groups().size()) {
			return false;
		}

		for (int index = 0; index < first.groups().size(); index++) {
			if (first.groups().get(index) != second.groups().get(index)) {
				return false;
			}
		}

		return true;
	}

	private static double depth(DrawJob job) {
		return VIEW_DEPTHS.get(job);
	}
}
