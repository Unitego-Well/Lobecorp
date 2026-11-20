package org.unitego.lobecorp.client.item.equipment;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

import java.util.Map;

public class LcEquipmentPose {
	public static Map<String, Part> capture(HumanoidModel<?> model) {
		return Map.of("head", pose(model.head), "body", pose(model.body),
				"left_arm", pose(model.leftArm), "right_arm", pose(model.rightArm),
				"left_leg", pose(model.leftLeg), "right_leg", pose(model.rightLeg), "root", pose(model.root()));
	}

	private static Part pose(ModelPart part) {
		return new Part(part.storePose(), part.visible);
	}

	public static class Part {
		private final PartPose pose;
		private final boolean visible;

		public Part(PartPose pose, boolean visible) {
			this.pose = pose;
			this.visible = visible;
		}

		public PartPose pose() {
			return pose;
		}

		public boolean visible() {
			return visible;
		}
	}
}
