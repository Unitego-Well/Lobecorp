package org.unitego.lobecorp.client.animation.player;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.joml.Matrix4d;
import org.joml.Vector2d;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LcBlockbenchGeometry {
	private static final double UNITS_PER_BLOCK = 16;
	private static final double EPSILON = 0.0001;
	private static final List<String> FACES = List.of("north", "east", "south", "west", "up", "down");

	public static Map<String, JsonObject> appendPlayer(JsonObject model, int texture, JsonArray elements, JsonArray outliner) {
		var bones = model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
		var groups = new LinkedHashMap<String, JsonObject>();
		for (var entry : bones) {
			var bone = entry.getAsJsonObject();
			var name = bone.get("name").getAsString();
			var group = node(name, bedrockPivot(bone));
			group.add("rotation", coordinates(bedrockRotation(bone)));
			group.add("children", new JsonArray());
			groups.put(name, group);
		}
		for (var entry : bones) {
			var bone = entry.getAsJsonObject();
			var name = bone.get("name").getAsString();
			var group = groups.get(name);
			var siblings = bone.has("parent")
					? groups.get(bone.get("parent").getAsString()).getAsJsonArray("children") : outliner;
			siblings.add(group);
			var children = group.getAsJsonArray("children");
			if (bone.has("cubes") && !name.equals("left_item") && !name.equals("right_item")) {
				for (var cube : bone.getAsJsonArray("cubes")) {
					var child = playerCube(cube.getAsJsonObject(), bone, name, texture);
					elements.add(child);
					children.add(child.get("uuid"));
				}
			}
			if (bone.has("locators")) {
				bone.getAsJsonObject("locators").entrySet().forEach(entryLocator -> {
					var locator = playerLocator(entryLocator.getKey(), entryLocator.getValue());
					elements.add(locator);
					children.add(locator.get("uuid"));
				});
			}
		}
		return groups;
	}

	/// 人形渲染坐标以格为单位，Blockbench 用模型单位，X 与 Y 的轴向相反。
	public static Matrix4d renderToPlayer(Vector3d armPivot) {
		return new Matrix4d().translation(armPivot).scale(-UNITS_PER_BLOCK, -UNITS_PER_BLOCK, UNITS_PER_BLOCK);
	}

	public static void appendGeo(BakedGeoModel model, String prefix, Matrix4d placement, int texture,
	                             double uvWidth, double uvHeight, JsonArray elements, JsonArray outliner) {
		if (model.isMissingno()) {
			throw new IllegalArgumentException("手持物品的 GeckoLib 模型未加载。");
		}
		for (var bone : model.topLevelBones()) {
			appendGeoBone(bone, prefix, placement, texture, uvWidth, uvHeight, elements, outliner);
		}
	}

	private static JsonObject playerCube(JsonObject cube, JsonObject bone, String name, int texture) {
		var result = node(name, bedrockPivot(cube));
		result.addProperty("type", "cube");
		var size = vector(cube.getAsJsonArray("size"));
		var origin = vector(cube.getAsJsonArray("origin"));
		var from = new Vector3d(-origin.x - size.x, origin.y, origin.z);
		result.add("from", coordinates(from));
		result.add("to", coordinates(new Vector3d(from).add(size)));
		result.add("rotation", coordinates(bedrockRotation(cube)));
		result.addProperty("inflate", number(cube, "inflate", number(bone, "inflate", 0)));
		result.addProperty("mirror_uv", flag(cube, "mirror", flag(bone, "mirror", false)));
		result.addProperty("autouv", 0);
		var uv = cube.get("uv");
		boolean boxUv = uv != null && uv.isJsonArray();
		result.addProperty("box_uv", boxUv);
		if (boxUv) {
			result.add("uv_offset", uv.deepCopy());
		}
		var faces = new JsonObject();
		for (var direction : FACES) {
			var face = new JsonObject();
			var mapped = uv != null && uv.isJsonObject() ? uv.getAsJsonObject().get(direction) : null;
			if (mapped == null || mapped.isJsonNull()) {
				face.add("uv", decimalArray(0, 0, 0, 0));
				if (boxUv) {
					face.addProperty("texture", texture);
				} else {
					face.add("texture", JsonNull.INSTANCE);
				}
			} else {
				var mapping = mapped.getAsJsonObject();
				var start = mapping.getAsJsonArray("uv");
				double u = start.get(0).getAsDouble();
				double v = start.get(1).getAsDouble();
				var extent = mapping.getAsJsonArray("uv_size");
				boolean horizontal = direction.equals("up") || direction.equals("down");
				boolean side = direction.equals("east") || direction.equals("west");
				double width = extent != null ? extent.get(0).getAsDouble() : (side ? size.z : size.x);
				double height = extent != null ? extent.get(1).getAsDouble() : (horizontal ? size.z : size.y);
				face.add("uv", horizontal ? decimalArray(u + width, v + height, u, v) : decimalArray(u, v, u + width, v + height));
				face.addProperty("rotation", number(mapping, "uv_rotation", 0));
				face.addProperty("texture", texture);
			}
			faces.add(direction, face);
		}
		result.add("faces", faces);
		return result;
	}

	private static JsonObject playerLocator(String name, JsonElement definition) {
		var location = definition.isJsonObject() ? definition.getAsJsonObject() : new JsonObject();
		var offset = vector(definition.isJsonArray() ? definition.getAsJsonArray() : location.getAsJsonArray("offset"));
		offset.x = -offset.x;
		var result = node(name, offset);
		result.remove("origin");
		result.addProperty("type", "locator");
		result.add("position", coordinates(offset));
		result.add("rotation", coordinates(bedrockRotation(location)));
		result.addProperty("ignore_inherited_scale", flag(location, "ignore_inherited_scale", false));
		return result;
	}

	private static void appendGeoBone(GeoBone bone, String prefix, Matrix4d parent, int texture, double uvWidth,
	                                  double uvHeight, JsonArray elements, JsonArray siblings) {
		var pivot = new Vector3d(bone.pivotX(), bone.pivotY(), bone.pivotZ()).div(UNITS_PER_BLOCK);
		var origin = parent.transformPosition(new Vector3d(pivot));
		var matrix = new Matrix4d(parent).translate(pivot)
				.rotateZYX(bone.baseRotZ(), bone.baseRotY(), bone.baseRotX()).translate(pivot.negate());
		var group = node(prefix + bone.name(), origin);
		var children = new JsonArray();
		group.add("children", children);
		siblings.add(group);
		if (bone instanceof CuboidGeoBone cuboid) {
			for (var cube : cuboid.cubes) {
				var element = geoCube(cube, matrix, texture, uvWidth, uvHeight);
				if (element != null) {
					elements.add(element);
					children.add(element.get("uuid"));
				}
			}
		} else if (bone.getClass() != GeoBone.class) {
			throw new IllegalArgumentException("骨骼包含非方块几何：" + bone.name());
		}
		for (var child : bone.children()) {
			appendGeoBone(child, prefix, matrix, texture, uvWidth, uvHeight, elements, children);
		}
	}

	private static JsonObject geoCube(GeoCube cube, Matrix4d bone, int texture,
	                                  double uvWidth, double uvHeight) {
		var cubePivot = new Vector3d(cube.pivot().x, cube.pivot().y, cube.pivot().z).div(UNITS_PER_BLOCK);
		var rotation = cube.rotation();
		var matrix = new Matrix4d(bone).translate(cubePivot)
				.rotateZYX(rotation.z, rotation.y, rotation.x).translate(cubePivot.negate());
		var faces = new ArrayList<CubeFace>();
		for (var quad : cube.quads()) {
			if (quad == null) {
				continue;
			}
			var points = quad.vertices();
			var positions = new Vector3d[points.length];
			var uv = new Vector2d[points.length];
			for (int index = 0; index < points.length; index++) {
				var vertex = points[index];
				positions[index] = new Vector3d(vertex.posX(), vertex.posY(), vertex.posZ());
				uv[index] = new Vector2d(vertex.texU() * uvWidth, vertex.texV() * uvHeight);
			}
			faces.add(new CubeFace(quad.direction().getName(), positions, uv, texture));
		}
		return faces.isEmpty() ? null : editableCube("cube", matrix, cubePivot.negate(), faces);
	}

	static JsonObject editableCube(String name, Matrix4d matrix, Vector3d pivot, List<CubeFace> faces) {
		var scale = matrix.getScale(new Vector3d());
		boolean reflected = matrix.determinant3x3() < 0;
		if (reflected) {
			scale.x = -scale.x;
		}
		var rotation = new Matrix4d(matrix).scale(1 / scale.x, 1 / scale.y, 1 / scale.z);
		var axisX = rotation.transformDirection(new Vector3d(1, 0, 0));
		var axisY = rotation.transformDirection(new Vector3d(0, 1, 0));
		var axisZ = rotation.transformDirection(new Vector3d(0, 0, 1));
		if (!scale.isFinite() || !axisX.isFinite() || !axisY.isFinite() || !axisZ.isFinite()
				|| Math.abs(axisX.cross(axisY).dot(axisZ) - 1) > EPSILON) {
			throw new IllegalArgumentException("模型变换无法表示为方块旋转与缩放。");
		}
		var origin = matrix.transformPosition(new Vector3d(pivot));
		var from = new Vector3d(Double.POSITIVE_INFINITY);
		var to = new Vector3d(Double.NEGATIVE_INFINITY);
		for (var face : faces) {
			for (var point : face.positions) {
				var local = new Vector3d(point).sub(pivot).mul(scale).add(origin);
				from.min(local);
				to.max(local);
			}
		}
		var result = node(name, origin);
		result.addProperty("type", "cube");
		result.addProperty("box_uv", false);
		result.addProperty("autouv", 0);
		result.add("from", coordinates(from));
		result.add("to", coordinates(to));
		result.add("rotation", coordinates(rotation.getEulerAnglesZYX(new Vector3d()).mul(180 / Math.PI)));
		var mapped = new JsonObject();
		for (var direction : FACES) {
			var empty = new JsonObject();
			empty.add("uv", decimalArray(0, 0, 0, 0));
			empty.add("texture", JsonNull.INSTANCE);
			mapped.add(direction, empty);
		}
		for (var face : faces) {
			String direction = switch (face.direction) {
				case "east" -> reflected ? "west" : "east";
				case "west" -> reflected ? "east" : "west";
				default -> face.direction;
			};
			if (!mapped.getAsJsonObject(direction).get("texture").isJsonNull()) {
				throw new IllegalArgumentException("同一个方块面包含多层几何。");
			}
			mapped.add(direction, faceUv(face, direction, pivot, origin, scale, from, to));
		}
		result.add("faces", mapped);
		return result;
	}

	private static JsonObject faceUv(CubeFace source, String direction, Vector3d pivot, Vector3d origin,
	                                 Vector3d scale, Vector3d from, Vector3d to) {
		var ordered = new Vector2d[4];
		for (int index = 0; index < source.positions.length; index++) {
			var point = new Vector3d(source.positions[index]).sub(pivot).mul(scale).add(origin);
			for (int corner = 0; corner < ordered.length; corner++) {
				if (ordered[corner] == null && point.distance(faceCorner(direction, from, to, corner)) <= EPSILON) {
					ordered[corner] = source.uv[index];
					break;
				}
			}
		}
		if (Arrays.asList(ordered).contains(null)) {
			throw new IllegalArgumentException("模型面无法表示为方块矩形面。");
		}
		for (int turns = 0; turns < 4; turns++) {
			var first = ordered[0];
			var last = ordered[3];
			if (ordered[1].distance(last.x, first.y) <= EPSILON && ordered[2].distance(first.x, last.y) <= EPSILON) {
				var result = new JsonObject();
				result.add("uv", decimalArray(first.x, first.y, last.x, last.y));
				result.addProperty("rotation", turns * 90);
				result.addProperty("texture", source.texture);
				return result;
			}
			ordered = new Vector2d[]{ordered[1], ordered[3], ordered[0], ordered[2]};
		}
		throw new IllegalArgumentException("模型贴图无法表示为方块矩形 UV。");
	}

	private static Vector3d faceCorner(String direction, Vector3d from, Vector3d to, int corner) {
		boolean right = (corner & 1) != 0;
		boolean bottom = (corner & 2) != 0;
		double vertical = bottom ? from.y : to.y;
		return switch (direction) {
			case "east" -> new Vector3d(to.x, vertical, right ? from.z : to.z);
			case "west" -> new Vector3d(from.x, vertical, right ? to.z : from.z);
			case "up" -> new Vector3d(right ? to.x : from.x, to.y, bottom ? to.z : from.z);
			case "down" -> new Vector3d(right ? to.x : from.x, from.y, bottom ? from.z : to.z);
			case "south" -> new Vector3d(right ? to.x : from.x, vertical, to.z);
			case "north" -> new Vector3d(right ? from.x : to.x, vertical, from.z);
			default -> throw new IllegalArgumentException("未知方块面：" + direction);
		};
	}

	static final class CubeFace {
		private final String direction;
		private final Vector3d[] positions;
		private final Vector2d[] uv;
		private final int texture;

		CubeFace(String direction, Vector3d[] positions, Vector2d[] uv, int texture) {
			this.direction = direction;
			this.positions = positions;
			this.uv = uv;
			this.texture = texture;
		}
	}

	private static Vector3d bedrockPivot(JsonObject definition) {
		var pivot = vector(definition.getAsJsonArray("pivot"));
		pivot.x = -pivot.x;
		return pivot;
	}

	private static Vector3d bedrockRotation(JsonObject definition) {
		return vector(definition.getAsJsonArray("rotation")).mul(-1, -1, 1);
	}

	private static double number(JsonObject object, String key, double fallback) {
		return object.has(key) ? object.get(key).getAsDouble() : fallback;
	}

	private static boolean flag(JsonObject object, String key, boolean fallback) {
		return object.has(key) ? object.get(key).getAsBoolean() : fallback;
	}

	private static Vector3d vector(JsonArray array) {
		return array == null ? new Vector3d()
				: new Vector3d(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
	}

	private static JsonObject node(String name, Vector3d origin) {
		var result = new JsonObject();
		result.addProperty("name", name);
		result.addProperty("uuid", UUID.randomUUID().toString());
		result.add("origin", coordinates(origin));
		return result;
	}

	private static JsonArray coordinates(Vector3d vector) {
		return decimalArray(vector.x, vector.y, vector.z);
	}

	private static JsonArray decimalArray(double... values) {
		var result = new JsonArray(values.length);
		for (double value : values) {
			result.add(value);
		}
		return result;
	}
}
