package org.unitego.lobecorp.world.virtualentity.curio;

import java.util.ArrayList;
import java.util.List;

public enum ComprehensionTentacle {
	LEFT_UPPER(true, "left_upper_attack", "right_upper_tentacle"),
	LEFT_MIDDLE(true, "left_middle_attack", "right_middle_tentacle"),
	LEFT_LOWER(true, "left_lower_attack", "right_lower_tentacle"),
	RIGHT_UPPER(false, "right_upper_attack", "left_upper_tentacle"),
	RIGHT_MIDDLE(false, "right_middle_attack", "left_middle_tentacle"),
	RIGHT_LOWER(false, "right_lower_attack", "left_lower_tentacle");

	private final boolean left;
	private final String clip;
	private final String root;
	private final List<String> bones;
	private final String started;
	private final List<String> aim;

	private ComprehensionTentacle(boolean left, String clip, String bone) {
		this.left = left;
		this.clip = clip;
		root = bone + "_root";
		var chain = new ArrayList<String>();
		chain.add(root);
		chain.add(bone);
		for (int index = 2; index <= 7; index++) {
			chain.add(bone + index);
		}
		bones = List.copyOf(chain);
		started = "v." + clip + ".started";
		aim = List.of("v." + clip + ".aim_x", "v." + clip + ".aim_y",
				"v." + clip + ".aim_z", "v." + clip + ".aim_w");
	}

	public boolean left() {
		return left;
	}

	public String clip() {
		return clip;
	}

	public String root() {
		return root;
	}

	public String tip() {
		return bones.getLast();
	}

	public List<String> bones() {
		return bones;
	}

	public String started() {
		return started;
	}

	public List<String> aim() {
		return aim;
	}
}
