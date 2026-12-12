package org.unitego.lobecorp.api.client.render.volume;

import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.util.client.render.volume.SdfVolumeUtil;

public record SdfSphere(Vec3 center, double radius) implements ISdfVolume {
	public SdfSphere {
		SdfVolumeUtil.requireFinite(center);
		SdfVolumeUtil.requirePositive(radius);
	}
}