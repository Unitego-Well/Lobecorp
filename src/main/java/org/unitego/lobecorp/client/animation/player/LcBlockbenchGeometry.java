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
import org.joml.Vector3d;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LcBlockbenchGeometry {
	private static final double UNITS_PER_BLOCK = 16;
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
				var mesh = geoMesh(cube, matrix, origin, texture, uvWidth, uvHeight);
				if (!mesh.getAsJsonObject("faces").isEmpty()) {
					elements.add(mesh);
					children.add(mesh.get("uuid"));
				}
			}
		}
		for (var child : bone.children()) {
			appendGeoBone(child, prefix, matrix, texture, uvWidth, uvHeight, elements, children);
		}
	}

	private static JsonObject geoMesh(GeoCube cube, Matrix4d bone, Vector3d origin, int texture,
	                                  double uvWidth, double uvHeight) {
		var cubePivot = new Vector3d(cube.pivot().x, cube.pivot().y, cube.pivot().z).div(UNITS_PER_BLOCK);
		var rotation = cube.rotation();
		var matrix = new Matrix4d(bone).translate(cubePivot)
				.rotateZYX(rotation.z, rotation.y, rotation.x).translate(cubePivot.negate());
		var mesh = node("cube", origin);
		mesh.addProperty("type", "mesh");
		var vertices = new JsonObject();
		var faces = new JsonObject();
		boolean reverse = matrix.determinant3x3() < 0;
		for (var quad : cube.quads()) {
			if (quad == null) {
				continue;
			}
			var face = new JsonObject();
			var order = new JsonArray();
			var uv = new JsonObject();
			var points = quad.vertices();
			String faceName = quad.direction().getName();
			for (int index = 0; index < points.length; index++) {
				var vertex = points[index];
				String key = faceName + index;
				var point = new Vector3d(vertex.posX(), vertex.posY(), vertex.posZ());
				vertices.add(key, coordinates(matrix.transformPosition(point).sub(origin)));
				uv.add(key, decimalArray(vertex.texU() * uvWidth, vertex.texV() * uvHeight));
				order.add(faceName + (reverse ? points.length - 1 - index : index));
			}
			face.add("vertices", order);
			face.add("uv", uv);
			face.addProperty("texture", texture);
			faces.add(faceName, face);
		}
		mesh.add("vertices", vertices);
		mesh.add("faces", faces);
		return mesh;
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
