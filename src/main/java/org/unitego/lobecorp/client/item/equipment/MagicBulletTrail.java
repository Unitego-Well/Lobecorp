package org.unitego.lobecorp.client.item.equipment;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.client.render.IrisRenderBridge;
import org.unitego.lobecorp.client.render.VisualShrink;
import org.unitego.lobecorp.client.render.WorldEffectGeometry;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.MagicBulletEffect;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class MagicBulletTrail {
	private static final int SIDES = 8;
	private static final int CORE_BLUE = 0xFFD1F4FF;
	private static final int EDGE_BLUE = 0xFF299DFF;
	private static final int TRAIL_BLUE = 0x703BAFFF;
	private static final double TRAIL_RADIUS = 0.085;
	private static List<Flight> flights = List.of();

	public static void extract(ExtractLevelRenderStateEvent event) {
		var level = event.getLevel();
		if (!level.hasData(LcAttachmentTypes.VIRTUAL_ENTITIES)) {
			clear();
			return;
		}
		var data = VirtualEntities.data(level);
		var captured = new ArrayList<Flight>();
		float partial = Minecraft.getInstance().isPaused() ? 0 : event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		var camera = event.getCamera().position();
		collect(data.mirrors().values(), camera, partial, captured);
		collect(data.entities().values(), camera, partial, captured);
		flights = List.copyOf(captured);
	}

	public static void render(@Nullable Matrix4fc view) {
		if (flights.isEmpty() || IrisRenderBridge.shadowPass()) {
			return;
		}
		WorldEffectGeometry.draw(view, false, output -> flights.forEach(flight -> core(output, flight)));
		WorldEffectGeometry.draw(view, true, output -> flights.forEach(flight -> trail(output, flight)));
	}

	public static void clear() {
		flights = List.of();
	}

	private static void collect(Collection<? extends VirtualEntity> entities, Vec3 camera, float partial, List<Flight> output) {
		for (var entity : entities) {
			if (entity instanceof MagicBulletEffect bullet && !bullet.isRemoved() && bullet.direction().lengthSqr() > 0) {
				output.add(new Flight(bullet.launch().subtract(camera), bullet.direction(), bullet.ageTicks() - 1 + partial, bullet.flightEnd()));
			}
		}
	}

	private static void core(VertexConsumer output, Flight flight) {
		double scale = VisualShrink.scale(flight.end - flight.age);
		if (scale == 0) {
			return;
		}
		var center = flight.positionAt(flight.age);
		var front = center.add(flight.axis.scale(0.22 * scale));
		var back = center.subtract(flight.axis.scale(0.15 * scale));
		for (int side = 0; side < SIDES; side++) {
			var first = center.add(flight.radial(side).scale(0.12 * scale));
			var second = center.add(flight.radial(side + 1).scale(0.12 * scale));
			quad(output, front, first, second, second, CORE_BLUE, EDGE_BLUE);
			quad(output, back, second, first, first, CORE_BLUE, EDGE_BLUE);
		}
	}

	private static void trail(VertexConsumer output, Flight flight) {
		double first = Math.max(0, flight.age - MagicBulletEffect.TRAIL_LIFETIME);
		double last = Math.min(flight.age, flight.end);
		for (double from = first; from < last; ) {
			double to = Math.min(Math.floor(from) + 1, last);
			var start = flight.positionAt(from);
			var end = flight.positionAt(to);
			double startWidth = TRAIL_RADIUS * VisualShrink.scale(MagicBulletEffect.TRAIL_LIFETIME - (flight.age - from));
			double endWidth = TRAIL_RADIUS * VisualShrink.scale(MagicBulletEffect.TRAIL_LIFETIME - (flight.age - to));
			int startColor = trailColor(start);
			int endColor = trailColor(end);
			for (int side = 0; side < SIDES; side++) {
				var edge = flight.radial(side);
				var next = flight.radial(side + 1);
				WorldEffectGeometry.vertex(output, start.add(edge.scale(startWidth)), startColor);
				WorldEffectGeometry.vertex(output, end.add(edge.scale(endWidth)), endColor);
				WorldEffectGeometry.vertex(output, end.add(next.scale(endWidth)), endColor);
				WorldEffectGeometry.vertex(output, start.add(next.scale(startWidth)), startColor);
			}
			from = to;
		}
	}

	private static int trailColor(Vec3 relative) {
		double fade = Math.clamp((relative.length() - 0.65) / 1.35, 0, 1);
		return TRAIL_BLUE & 0xFFFFFF | (int) ((TRAIL_BLUE >>> 24) * fade * fade) << 24;
	}

	private static void quad(VertexConsumer output, Vec3 first, Vec3 second, Vec3 third, Vec3 fourth,
	                         int firstColor, int color) {
		WorldEffectGeometry.vertex(output, first, firstColor);
		WorldEffectGeometry.vertex(output, second, color);
		WorldEffectGeometry.vertex(output, third, color);
		WorldEffectGeometry.vertex(output, fourth, color);
	}

	private static class Flight {
		private final Vec3 start;
		private final Vec3 axis;
		private final double age;
		private final int end;
		private final List<Vec3> ring;

		private Flight(Vec3 start, Vec3 axis, double age, int end) {
			this.start = start;
			this.axis = axis;
			this.age = Math.max(0, age);
			this.end = end;
			var radial = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
			var tangent = axis.cross(radial);
			var sides = new ArrayList<Vec3>(SIDES);
			for (int side = 0; side < SIDES; side++) {
				double angle = side * Math.TAU / SIDES;
				sides.add(radial.scale(Math.cos(angle)).add(tangent.scale(Math.sin(angle))));
			}
			ring = List.copyOf(sides);
		}

		private Vec3 radial(int side) {
			return ring.get(side % SIDES);
		}

		private Vec3 positionAt(double flightTicks) {
			return start.add(axis.scale(flightTicks * MagicBulletEffect.SPEED));
		}
	}
}
