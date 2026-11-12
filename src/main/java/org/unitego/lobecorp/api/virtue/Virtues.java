package org.unitego.lobecorp.api.virtue;

import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;

public class Virtues {
	public static double points(LivingEntity entity, VirtueType type) {
		return VirtueUtil.points(entity, type);
	}

	public static void setPoints(LivingEntity entity, VirtueType type, double points) {
		VirtueUtil.setPoints(entity, type, points);
	}

	public static VirtueRating rating(LivingEntity entity, VirtueType type) {
		return VirtueUtil.rating(entity, type);
	}

	public static boolean meets(LivingEntity entity, VirtueType type, VirtueRating required) {
		return VirtueUtil.meets(entity, type, required);
	}
}
