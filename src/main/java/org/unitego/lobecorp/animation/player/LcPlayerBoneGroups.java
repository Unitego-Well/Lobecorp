package org.unitego.lobecorp.animation.player;

import java.util.Set;

public interface LcPlayerBoneGroups {
	Set<String> LEGS = Set.of("left_leg", "right_leg");
	Set<String> HEAD = Set.of("head");
	Set<String> ARMS = Set.of("left_arm", "right_arm");
	Set<String> UPPER_BODY = Set.of("body", "left_arm", "right_arm", "left_item", "right_item");
}
