package org.unitego.lobecorp.client.horde;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.client.horde.HordeGroundCache.Sample;
import org.unitego.lobecorp.config.client.HordeVisualConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// 地面覆盖单元按世界坐标固定；碎屑独立分散补发。
public class HordeGroundParticles {
	private static final double CELL_SIZE = 3;
	private static final int CELL_STRIDE = 137;
	private static final Map<UUID, Long> cursors = new HashMap<>();

	public static void tick(List<HordeClient.ClientHorde> events, long tick) {
		var minecraft = Minecraft.getInstance();
		var level = minecraft.level;
		var player = minecraft.player;
		if (level == null || player == null) {
			clear();
			return;
		}

		var density = minecraft.options.particles().get();
		if (density == ParticleStatus.MINIMAL) {
			return;
		}

		var camera = minecraft.gameRenderer.getMainCamera().position();
		double range = HordeVisualConfig.PARTICLE_RANGE.get();
		int due = 0;
		for (int step = 0; step < HordeVisualConfig.PARTICLE_FREQUENCY_MULTIPLIER; step++) {
			if ((tick * HordeVisualConfig.PARTICLE_FREQUENCY_MULTIPLIER + step) % HordeVisualConfig.PARTICLE_INTERVAL.get() == 0) {
				due++;
			}
		}
		long budget = (long) HordeVisualConfig.FRAGMENT_GROUPS.get() * HordeVisualConfig.PARTICLE_GROUP_MULTIPLIER * due;
		int radius = (int) Math.ceil(range / CELL_SIZE), side = radius * 2 + 1;
		int firstX = (int) Math.floor(camera.x / CELL_SIZE) - radius;
		int firstZ = (int) Math.floor(camera.z / CELL_SIZE) - radius;
		int count = side * side;
		for (var event : events) {
			long cursor = cursors.getOrDefault(event.id, 0L);
			for (long emitted = 0; emitted < budget; emitted++) {
				int index = (int) ((cursor++ % count) * CELL_STRIDE % count);
				int x = firstX + index % side, z = firstZ + index / side;
				emitCell(level, density, event, x, z, camera, range);
			}
			cursors.put(event.id, cursor);
		}
	}

	private static void emitCell(ClientLevel level, ParticleStatus density, HordeClient.ClientHorde event,
	                             int cellX, int cellZ, Vec3 camera, double range) {
		var center = new Vec3((cellX + 0.5) * CELL_SIZE, camera.y, (cellZ + 0.5) * CELL_SIZE);
		if (surface(event, center, camera, range) == null) {
			return;
		}

		var random = level.getRandom();
		var candidate = center.add((random.nextDouble() - 0.5) * CELL_SIZE * 0.8, 0,
				(random.nextDouble() - 0.5) * CELL_SIZE * 0.8);
		var sample = surface(event, candidate, camera, range);
		if (sample == null || density == ParticleStatus.DECREASED && random.nextInt(3) == 0) {
			return;
		}

		var state = sample.state();
		if (!state.isAir() && state.getFluidState().isEmpty()) {
			Minecraft.getInstance().particleEngine.createParticle(new BlockParticleOption(ParticleTypes.BLOCK, state),
					candidate.x, (sample.height() + 0.02) + 0.04, candidate.z, (random.nextDouble() - 0.5) * 0.12, 0.035,
					(random.nextDouble() - 0.5) * 0.12);
		}
	}

	private static @Nullable Sample surface(HordeClient.ClientHorde event, Vec3 candidate, Vec3 camera, double range) {
		double dx = candidate.x - camera.x, dz = candidate.z - camera.z;
		if (dx * dx + dz * dz > range * range) {
			return null;
		}

		double station = event.tide.particleStation(candidate);
		double time = event.time(0);
		var center = event.tide.world(station, 0);
		var direction = event.tide.forward(station);
		double lateral = -(candidate.x - center.x) * direction.z + (candidate.z - center.z) * direction.x;
		double projected = station + (candidate.x - center.x) * direction.x + (candidate.z - center.z) * direction.z;
		if (projected < Math.max(0, (time - event.stop) * event.speed)
				|| projected > Math.min(event.length, time * event.speed)
				|| Math.abs(lateral) > event.columns * event.columnSpacing() / 2) {
			return null;
		}

		var sample = HordeGroundCache.sample(candidate.x, candidate.z);
		if (sample == null) {
			return null;
		}

		var point = new Vec3(candidate.x, sample.height() + 0.02, candidate.z);
		if (point.distanceToSqr(camera) > range * range) {
			return null;
		}
		return sample;
	}

	public static void remove(UUID eventId) {
		cursors.remove(eventId);
	}

	public static void clear() {
		cursors.clear();
	}
}
