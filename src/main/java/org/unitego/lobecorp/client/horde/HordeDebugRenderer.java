package org.unitego.lobecorp.client.horde;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.registry.client.entity.LcDebugEntries;
import org.unitego.seedoflight.api.client.horde.HordeTide;

/// 浪潮调试 Gizmo：线路包围、分割割圆与潮头潮尾采样点，复用原版调试管线。
public class HordeDebugRenderer implements DebugRenderer.SimpleDebugRenderer {
	/// 分割割圆：禁入核心本身，半径就是 GPU 让步使用的半径。
	private static final int SPLIT_COLOR = 0xFFFF4040;
	/// 潮头采样点。
	private static final int HEAD_COLOR = 0xFF00FF00;
	/// 潮尾采样点。
	private static final int TAIL_COLOR = 0xFF00A0FF;

	private static Vec3 position(HordeClient.ClientHorde event, long row, double now) {
		return event.tide.position(row, event.columns / 2, event.columns, now, event.rowSpacing(),
				event.columnSpacing(), event.speed);
	}

	@Override
	public void emitGizmos(double camX, double camY, double camZ, @NonNull DebugValueAccess values,
	                       @NonNull Frustum frustum, float partialTick) {
		var entries = Minecraft.getInstance().debugEntries;
		if (!entries.isCurrentlyEnabled(LcDebugEntries.HORDE_RANGES)) {
			return;
		}

		for (var range : HordeClient.debugRanges()) {
			Gizmos.cuboid(range.bounds(), GizmoStyle.stroke(range.color()));
		}
		for (var event : HordeClient.events()) {
			if (!event.ready || event.failed || event.tide == null) {
				continue;
			}

			for (var circle : event.split.circles()) {
				if (circle.radius() > 0.05) {
					var center = event.origin.add(circle.centerX(), circle.minimumY() + 0.05, circle.centerZ());
					Gizmos.circle(center, (float) circle.radius(), GizmoStyle.stroke(SPLIT_COLOR));
					Gizmos.point(center, SPLIT_COLOR, 0.8f);
				}
			}

			double now = event.time(0);
			long tailRow = (long) Math.floor(Math.min(HordeTide.head(now, event.speed), event.length) / event.rowSpacing());
			Gizmos.point(position(event, 0, now), HEAD_COLOR, 1.6f);
			if (tailRow > 0) {
				Gizmos.point(position(event, tailRow, now), TAIL_COLOR, 1.6f);
			}
		}
	}
}
