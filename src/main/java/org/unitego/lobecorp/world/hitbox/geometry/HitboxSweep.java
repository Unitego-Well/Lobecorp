package org.unitego.lobecorp.world.hitbox.geometry;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/// 有限精度的刚体姿态扫掠：中心线性插值，欧拉各轴按最短角插值。
/// 凸体平移连续检测；旋转表面误差界为 0.025 格，非凸形状仍按该距离采样。
/// 不膨胀窄筛形状，也不对环形取凸包，保留原几何算法的空洞语义及数值误差。
public class HitboxSweep {
	/// 默认采样空间分辨率，单位为方块。
	private static final double SAMPLE_DISTANCE = 0.025;

	/// 整段中心线包围盒扩张外接球，覆盖任意中间旋转。
	public static AABB bounds(HitboxGeometry.Pose from, HitboxGeometry.Pose to) {
		double radius = Math.max(radius(from), radius(to));
		return new AABB(from.position(), to.position()).inflate(radius);
	}

	public static boolean intersects(HitboxGeometry.Pose from, HitboxGeometry.Pose to, AABB target) {
		if (!from.size().equals(to.size())) {
			// 尺寸变化不定义插值规则，本帧只使用新姿态。
			return HitboxGeometry.intersects(to, target);
		}
		var delta = new Vec3(angle(to.rotation().x - from.rotation().x),
				angle(to.rotation().y - from.rotation().y), angle(to.rotation().z - from.rotation().z));
		Vec3 movement = to.position().subtract(from.position());
		double r = radius(from);
		if (!Double.isFinite(r) || !finite(movement) || !finite(delta)
				|| !finite(from.position()) || !finite(to.position())) {
			return false;
		}
		boolean convex = switch (from.size()) {
			case SphereSize _, BoxSize _, CylinderSize _, ConeSize _, EllipsoidSize _ -> true;
			// 当前扇形构造器限制为 0..180 度，因此是凸体；不扩大其角度语义。
			case SectorCylinderSize sector -> sector.angleDegrees() >= 0 && sector.angleDegrees() <= 180;
			default -> false;
		};
		if (convex && delta.lengthSqr() == 0) {
			return HitboxGeometry.intersectsTranslation(from, movement, target);
		}
		// 外接球与目标的 slab 区间裁剪，排除不可能接触的长距离平移。
		double[] interval = {0, 1};
		var expanded = target.inflate(r);
		if (!clip(from.position().x, movement.x, expanded.minX, expanded.maxX, interval)
				|| !clip(from.position().y, movement.y, expanded.minY, expanded.maxY, interval)
				|| !clip(from.position().z, movement.z, expanded.minZ, expanded.maxZ, interval)) {
			return false;
		}
		double span = interval[1] - interval[0];
		double travel = convex ? 0 : movement.length() * span;
		travel += r * Math.toRadians(Math.abs(delta.x) + Math.abs(delta.y) + Math.abs(delta.z)) * span;
		double count = Math.ceil(travel / SAMPLE_DISTANCE);
		if (!Double.isFinite(count) || count >= Long.MAX_VALUE) {
			throw new IllegalArgumentException("Sweep resolution exceeds representable sample count");
		}
		long steps = Math.max(1, (long) count);
		for (long index = 0; ; index++) {
			double t = interval[0] + span * ((double) index / steps);
			var pose = new HitboxGeometry.Pose(to.size(), from.position().add(movement.scale(t)),
					from.rotation().add(delta.scale(t)));
			boolean hit;
			if (convex && index < steps) {
				hit = HitboxGeometry.intersectsTranslation(pose, movement.scale(span / steps), target);
			} else {
				hit = HitboxGeometry.intersects(pose, target);
			}
			if (hit) {
				return true;
			}
			if (index == steps) {
				break;
			}
		}
		return false;
	}

	private static boolean finite(Vec3 value) {
		return Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
	}

	private static boolean clip(double start, double delta, double min, double max, double[] interval) {
		if (delta == 0) {
			return start >= min && start <= max;
		}
		double a = (min - start) / delta;
		double b = (max - start) / delta;
		interval[0] = Math.max(interval[0], Math.min(a, b));
		interval[1] = Math.min(interval[1], Math.max(a, b));
		return interval[0] <= interval[1];
	}

	private static double radius(HitboxGeometry.Pose pose) {
		var box = HitboxGeometry.boundingBox(new HitboxGeometry.Pose(pose.size(), Vec3.ZERO, Vec3.ZERO));
		double x = Math.max(Math.abs(box.minX), Math.abs(box.maxX));
		double y = Math.max(Math.abs(box.minY), Math.abs(box.maxY));
		double z = Math.max(Math.abs(box.minZ), Math.abs(box.maxZ));
		return Math.sqrt(x * x + y * y + z * z);
	}

	private static double angle(double degrees) {
		return degrees - 360.0 * Math.floor((degrees + 180.0) / 360.0);
	}
}
