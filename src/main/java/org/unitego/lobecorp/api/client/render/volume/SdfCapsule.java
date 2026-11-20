package org.unitego.lobecorp.api.client.render.volume;

import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.util.client.render.volume.SdfVolumeUtil;

/// 线段与球的闵可夫斯基和；端点重合时按球求值。
public record SdfCapsule(Vec3 start, Vec3 end, double radius) implements ISdfVolume {
	public SdfCapsule {
		SdfVolumeUtil.requireFinite(start);
		SdfVolumeUtil.requireFinite(end);
		SdfVolumeUtil.requirePositive(radius);
	}
}