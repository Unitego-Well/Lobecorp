package org.unitego.lobecorp.registry.animation;

import java.util.Map;
import org.unitego.seedoflight.api.animation.resource.LcAnimationMirror;

public interface LcAnimationMirrors {
	LcAnimationMirror PLAYER = new LcAnimationMirror(Map.of(
			"right_arm", "left_arm",
			"right_leg", "left_leg",
			"right_item", "left_item"));
}
