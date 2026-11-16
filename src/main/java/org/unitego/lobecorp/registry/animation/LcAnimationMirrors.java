package org.unitego.lobecorp.registry.animation;

import org.unitego.lobecorp.animation.resource.LcAnimationMirror;

import java.util.Map;

public interface LcAnimationMirrors {
	LcAnimationMirror PLAYER = new LcAnimationMirror(Map.of(
			"right_arm", "left_arm",
			"right_leg", "left_leg",
			"right_item", "left_item"));
}
