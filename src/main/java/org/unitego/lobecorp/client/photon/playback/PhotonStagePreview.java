package org.unitego.lobecorp.client.photon.playback;

import org.unitego.lobecorp.client.photon.playback.PhotonEffectPhasePlan.Phase;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/// 预览只提交自己的贡献；切换目标或关闭编辑器时释放原目标。
public final class PhotonStagePreview implements AutoCloseable {

	private final PhotonBloomContributions contributions;
	private @Nullable Object target;

	public PhotonStagePreview() {
		this(PhotonBloomContributions.RENDER);
	}

	PhotonStagePreview(PhotonBloomContributions contributions) {
		this.contributions = contributions;
	}

	public void submit(Object resolvedTarget, PhotonEffectPhasePlan plan, Phase phase, double time,
	                   double duration, Map<String, List<Float>> parameters, double exitBase) {
		double value = plan.sampleBloom(phase, time, duration, parameters, exitBase);
		if (target != resolvedTarget) {
			close();
		}
		contributions.put(resolvedTarget, this, value);
		target = resolvedTarget;
	}

	@Override
	public void close() {
		if (target != null) {
			contributions.release(target, this);
			target = null;
		}
	}
}
