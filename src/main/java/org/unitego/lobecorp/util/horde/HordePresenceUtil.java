package org.unitego.lobecorp.util.horde;

import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.integration.ModContributions;

/// 客户端表现与服务端预警共用的潮空间判定；不包含动画和音效时序。
public class HordePresenceUtil {
	public static double head(double time, double speed, double length) {
		return ModContributions.active().marchDistance(time, speed, length);
	}

	public static double tail(double time, double stop, double speed, double length) {
		return ModContributions.active().marchDistance(time - stop, speed, head(time, speed, length));
	}

	public static double center(double head, double tail) {
		return (head + tail) / 2;
	}

	public static double arrival(double station, double time, double speed) {
		return station / speed - time;
	}

	/// 站程和横向投影共同限制范围，端点外侧不能被投影钳制误判为内部。
	public static boolean contains(Vec3 observer, double station, Vec3 center, Vec3 forward,
	                               double from, double to, double halfWidth) {
		return ModContributions.active().withinCorridor(observer, station, center, forward, from, to, halfWidth);
	}
}
