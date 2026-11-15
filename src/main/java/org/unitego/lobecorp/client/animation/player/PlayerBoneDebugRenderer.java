package org.unitego.lobecorp.client.animation.player;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.client.animation.LcClientAnimations;

import java.util.*;

public final class PlayerBoneDebugRenderer implements DebugRenderer.SimpleDebugRenderer {
	private final Minecraft minecraft;
	private final Map<String, Geometry> geometries = new HashMap<>();

	public PlayerBoneDebugRenderer(Minecraft minecraft) {
		this.minecraft = minecraft;
	}

	@Override
	public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess values,
	                       Frustum frustum, float partialTick) {
		if (minecraft.level == null) {
			geometries.clear();
			return;
		}
		var retained = new HashSet<String>();
		for (var snapshot : LcClientAnimations.snapshots()) {
			var owner = minecraft.level.getEntity(snapshot.ownerEntityId());
			if (!(owner instanceof Player) || snapshot.playerPolicy() == null
					|| owner == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
				continue;
			}
			var model = snapshot.content().modelJson();
			retained.add(model);
			if (!frustum.isVisible(owner.getBoundingBox().inflate(8))) {
				continue;
			}
			var geometry = geometries.computeIfAbsent(model, PlayerBoneDebugRenderer::parse);
			for (var bone : geometry.skeleton().bones().values()) {
				var anchor = geometry.skeleton().boneMatrix(snapshot.pose(), bone.name(), snapshot.worldTransform());
				var origin = point(anchor, 0, 0, 0);
				Gizmos.arrow(origin, point(anchor, .35, 0, 0), 0xFFFF4040);
				Gizmos.arrow(origin, point(anchor, 0, .35, 0), 0xFF40FF40);
				Gizmos.arrow(origin, point(anchor, 0, 0, .35), 0xFF4080FF);
				var pivot = bone.pivot();
				var matrix = new Matrix4d(anchor).translate(-pivot.x, -pivot.y, -pivot.z);
				for (var cube : geometry.cubes().getOrDefault(bone.name(), List.of())) {
					var corners = cube.corners().stream().map(position ->
							point(matrix, position.x, position.y, position.z)).toList();
					for (int corner = 0; corner < corners.size(); corner++) {
						if ((corner & cube.collapsedAxes()) != 0) {
							continue;
						}
						for (int axis = 1; axis <= 4; axis <<= 1) {
							if ((corner & axis) == 0 && (cube.collapsedAxes() & axis) == 0) {
								Gizmos.line(corners.get(corner), corners.get(corner | axis), 0xFFFFFF00);
							}
						}
					}
				}
			}
		}
		geometries.keySet().retainAll(retained);
	}

	private static Geometry parse(String json) {
		var skeleton = LcSkeleton.parse(json);
		var cubes = new HashMap<String, List<Cube>>();
		var model = JsonParser.parseString(json).getAsJsonObject()
				.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		for (var element : model.getAsJsonArray("bones")) {
			var bone = element.getAsJsonObject();
			if (!bone.has("cubes")) {
				continue;
			}
			var parts = new ArrayList<Cube>();
			for (var entry : bone.getAsJsonArray("cubes")) {
				var cube = entry.getAsJsonObject();
				var origin = vector(cube, "origin");
				var size = vector(cube, "size");
				var pivot = vector(cube, "pivot");
				var rotation = vector(cube, "rotation");
				double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble()
						: bone.has("inflate") ? bone.get("inflate").getAsDouble() : 0;
				var matrix = new Matrix4d().translation(pivot.x / 16, pivot.y / 16, -pivot.z / 16)
						.rotateZYX(-Math.toRadians(rotation.z), -Math.toRadians(rotation.y), Math.toRadians(rotation.x))
						.translate(-pivot.x / 16, -pivot.y / 16, pivot.z / 16);
				var corners = new ArrayList<Vec3>(8);
				for (int corner = 0; corner < 8; corner++) {
					double x = origin.x + ((corner & 1) == 0 ? -inflate : size.x + inflate);
					double y = origin.y + ((corner & 2) == 0 ? -inflate : size.y + inflate);
					double z = origin.z + ((corner & 4) == 0 ? -inflate : size.z + inflate);
					corners.add(point(matrix, x / 16, y / 16, -z / 16));
				}
				int collapsedAxes = (size.x + 2 * inflate == 0 ? 1 : 0)
						| (size.y + 2 * inflate == 0 ? 2 : 0) | (size.z + 2 * inflate == 0 ? 4 : 0);
				parts.add(new Cube(List.copyOf(corners), collapsedAxes));
			}
			cubes.put(bone.get("name").getAsString(), List.copyOf(parts));
		}
		return new Geometry(skeleton, Map.copyOf(cubes));
	}

	private static Vec3 vector(JsonObject object, String key) {
		if (!object.has(key)) {
			return Vec3.ZERO;
		}
		var values = object.getAsJsonArray(key);
		return new Vec3(values.get(0).getAsDouble(), values.get(1).getAsDouble(), values.get(2).getAsDouble());
	}

	private static Vec3 point(Matrix4d matrix, double x, double y, double z) {
		var point = matrix.transformPosition(new Vector3d(x, y, z));
		return new Vec3(point.x, point.y, point.z);
	}

	private record Cube(List<Vec3> corners, int collapsedAxes) {
	}

	private record Geometry(LcSkeleton skeleton, Map<String, List<Cube>> cubes) {
	}
}
