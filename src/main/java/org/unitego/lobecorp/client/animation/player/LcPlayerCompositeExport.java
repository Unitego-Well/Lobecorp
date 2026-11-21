package org.unitego.lobecorp.client.animation.player;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.unitego.lobecorp.animation.player.LcPlayerRig;
import org.unitego.lobecorp.animation.pose.LcSkeletalPose;
import org.unitego.lobecorp.animation.pose.LcSkeleton;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.mixin.minecraft.client.ItemRenderLayerAccessor;
import org.unitego.lobecorp.mixin.minecraft.client.ItemStackRenderStateAccessor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;

public class LcPlayerCompositeExport {


	public static Path export(String name, List<Part> extraParts) throws IOException {
		if (!name.matches("[a-zA-Z0-9_-]{1,64}")) {
			throw new IllegalArgumentException("文件名只能包含字母、数字、下划线和连字符，长度为 1 至 64。");
		}

		var playerJson = readModel(LcPlayerRig.MODEL_ID);
		var rig = LcPlayerRig.parse(playerJson.toString());
		if (rig == null) {
			throw new IllegalArgumentException("玩家模型缺少骨架映射。");
		}

		var player = Minecraft.getInstance().player;
		if (player == null) {
			throw new IllegalArgumentException("请进入世界后导出。");
		}

		var document = new JsonObject();
		var meta = new JsonObject();
		meta.addProperty("format_version", "4.10");
		meta.addProperty("model_format", "free");
		meta.addProperty("box_uv", false);
		document.add("meta", meta);
		document.addProperty("name", name);
		document.add("lobecorp:player", playerJson.get("lobecorp:player").deepCopy());
		var resolution = new JsonObject();
		resolution.addProperty("width", 64);
		resolution.addProperty("height", 64);
		document.add("resolution", resolution);
		var elements = new JsonArray();
		var outliner = new JsonArray();
		var textures = new JsonArray();
		int skin = addTexture(textures, player.getSkin().body().texturePath());
		var playerGeometry = playerJson.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		for (var entry : playerGeometry.getAsJsonArray("bones")) {
			var bone = entry.getAsJsonObject();
			String boneName = bone.get("name").getAsString();
			if (boneName.equals("left_item") || boneName.equals("right_item")) {
				bone.remove("cubes");
			}
		}
		var groups = appendModel(playerJson, "", new Matrix4d(), skin, elements, outliner);
		appendHand(player, player.getMainArm(), rig, groups, elements, textures);
		appendHand(player, player.getMainArm().getOpposite(), rig, groups, elements, textures);
		for (var part : extraParts) {
			var parent = groups.get(part.bone());
			if (parent == null) {
				throw new IllegalArgumentException("玩家模型不存在骨骼：" + part.bone());
			}

			var pivot = vector(parent.getAsJsonArray("origin"));
			var transform = part.context().startsWith("thirdperson_")
					? handPlacement(pivot, rig, part.context().endsWith("lefthand"))
					: new Matrix4d().translation(pivot).scale(16);
			transform.mul(display(part.displayModel(), part.context())).translate(0.5, 0.51, 0.5)
					.scale(1.0 / 16, 1.0 / 16, -1.0 / 16);

			int texture = addTexture(textures, part.texture());
			appendModel(readModel(part.model()), "part_" + textures.size() + "_", transform, texture,
					elements, parent.getAsJsonArray("children"));
		}

		document.add("elements", elements);
		document.add("outliner", outliner);
		document.add("textures", textures);
		var directory = Minecraft.getInstance().gameDirectory.toPath().resolve("exports/lobecorp/player");
		Files.createDirectories(directory);
		var path = directory.resolve(name + ".bbmodel");
		try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8,
				StandardOpenOption.CREATE_NEW)) {
			new GsonBuilder().setPrettyPrinting().create().toJson(document, writer);
		}
		return path;
	}

	private static void appendHand(Player player, HumanoidArm arm, LcPlayerRig rig, Map<String, JsonObject> groups,
	                               JsonArray elements, JsonArray textures) throws IOException {
		boolean left = arm == HumanoidArm.LEFT;
		var hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		var stack = player.getItemInHand(hand);
		if (stack.isEmpty() || !ItemHands.canUse(player, hand)) {
			return;
		}

		String side = left ? "left" : "right";
		var context = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
		var renderState = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForLiving(renderState, stack, context, player);
		var layers = (ItemStackRenderStateAccessor) renderState;
		var armGroup = groups.get(side + "_arm");
		var children = groups.get(side + "_item").getAsJsonArray("children");
		var grip = handPlacement(vector(armGroup.getAsJsonArray("origin")), rig, left);
		var spriteTextures = new IdentityHashMap<TextureAtlasSprite, Integer>();
		for (int index = 0; index < layers.lobecorp$getActiveLayerCount(); index++) {
			var layer = layers.lobecorp$getLayers()[index];
			var access = (ItemRenderLayerAccessor) layer;
			var poses = new PoseStack();
			access.lobecorp$applyTransform(poses.last());
			var placement = new Matrix4d(grip).mul(poses.last().pose());
			String prefix = side + "_item_" + index + "_";
			if (access.lobecorp$getSpecialArgument() instanceof GeckolibItemSpecialRenderer.RenderData<?> geo) {
				var model = geo.renderer().getGeoModel().getModelResource(geo.renderState());
				var texture = geo.renderer().getTextureLocation(geo.renderState());
				int textureIndex = addTexture(textures, texture);
				placement.translate(0.5, 0.51, 0.5).scale(1.0 / 16, 1.0 / 16, -1.0 / 16);
				appendModel(readModel(model), prefix, placement, textureIndex, elements, children);
			} else if (access.lobecorp$getSpecialRenderer() == null) {
				appendQuads(layer.prepareQuadList(), prefix, placement, elements, children, textures, spriteTextures);
			} else {
				throw new IllegalArgumentException("当前特殊渲染器无法导出：" + BuiltInRegistries.ITEM.getKey(stack.getItem()));
			}
		}
	}

	private static Matrix4d handPlacement(Vector3d armPivot, LcPlayerRig rig, boolean left) {
		return new Matrix4d().translation(armPivot).scale(16, -16, 16).mul(rig.grip(left));
	}

	private static void appendQuads(List<BakedQuad> quads, String prefix, Matrix4d placement, JsonArray elements,
	                                JsonArray children, JsonArray textures, Map<TextureAtlasSprite, Integer> spriteTextures) throws IOException {
		if (quads.isEmpty()) {
			return;
		}
		var mesh = new JsonObject();
		mesh.addProperty("name", prefix + "mesh");
		mesh.addProperty("type", "mesh");
		mesh.addProperty("uuid", UUID.randomUUID().toString());
		mesh.add("origin", array(new Vector3d()));
		var vertices = new JsonObject();
		var faces = new JsonObject();
		boolean reverseWinding = placement.determinant3x3() < 0;
		for (int index = 0; index < quads.size(); index++) {
			var quad = quads.get(index);
			var sprite = quad.materialInfo().sprite();
			var contents = sprite.contents();
			Integer textureIndex = spriteTextures.get(sprite);
			if (textureIndex == null) {
				textureIndex = addTexture(textures, contents.name(), png(contents.getOriginalImage()),
						contents.getOriginalImage().getWidth(), contents.getOriginalImage().getHeight());
				spriteTextures.put(sprite, textureIndex);
			}
			var face = new JsonObject();
			var order = new JsonArray();
			var uv = new JsonObject();
			int base = index * BakedQuad.VERTEX_COUNT;
			for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
				String key = "v" + (base + vertex);
				vertices.add(key, array(placement.transformPosition(new Vector3d(quad.position(vertex)))));
				int orderedVertex = reverseWinding ? BakedQuad.VERTEX_COUNT - 1 - vertex : vertex;
				order.add("v" + (base + orderedVertex));
				long packed = quad.packedUV(vertex);
				var point = new JsonArray();
				point.add((UVPair.unpackU(packed) - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * contents.width());
				point.add((UVPair.unpackV(packed) - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * contents.height());
				uv.add(key, point);
			}
			face.add("vertices", order);
			face.add("uv", uv);
			face.addProperty("texture", textureIndex);
			faces.add("f" + index, face);
		}
		mesh.add("vertices", vertices);
		mesh.add("faces", faces);
		elements.add(mesh);
		children.add(mesh.get("uuid"));
	}

	private static Matrix4d display(Identifier model, String context) throws IOException {
		var definitions = new LinkedHashMap<String, JsonElement>();
		loadDisplay(model, definitions, new ArrayList<>());
		var definition = definitions.get(context);
		if (definition == null && context.equals("thirdperson_lefthand")) {
			definition = definitions.get("thirdperson_righthand");
		}

		var poses = new PoseStack();
		var transform = definition == null ? ItemTransform.NO_TRANSFORM
				: new GsonBuilder().registerTypeAdapter(ItemTransform.class, new ItemTransform.Deserializer())
				.create().fromJson(definition, ItemTransform.class);
		transform.apply(context.endsWith("lefthand"), poses.last());
		return new Matrix4d(poses.last().pose());
	}

	private static void loadDisplay(Identifier model, Map<String, JsonElement> result,
	                                List<Identifier> visited) throws IOException {
		if (model.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && model.getPath().startsWith("builtin/")) {
			return;
		}
		if (visited.contains(model)) {
			throw new IllegalArgumentException("物品模型父级循环：" + model);
		}
		visited.add(model);
		var json = read(model.withPath("models/" + model.getPath() + ".json"));
		if (json.has("parent")) {
			loadDisplay(Identifier.parse(json.get("parent").getAsString()), result, visited);
		}
		if (json.has("display")) {
			json.getAsJsonObject("display").entrySet().forEach(entry -> result.put(entry.getKey(), entry.getValue()));
		}
	}

	private static JsonObject readModel(Identifier id) throws IOException {
		return read(id.withPath("geckolib/models/" + id.getPath() + ".geo.json"));
	}

	private static JsonObject read(Identifier id) throws IOException {
		try (var reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static int addTexture(JsonArray textures, Identifier id) throws IOException {
		byte[] bytes;
		var loaded = Minecraft.getInstance().getTextureManager().getTexture(id);
		if (loaded instanceof DynamicTexture dynamic && dynamic.getPixels() != null) {
			bytes = png(dynamic.getPixels());
		} else {
			try (var stream = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open()) {
				bytes = stream.readAllBytes();
			}
		}
		try (var image = NativeImage.read(bytes)) {
			return addTexture(textures, id, bytes, image.getWidth(), image.getHeight());
		}
	}

	private static byte[] png(NativeImage pixels) throws IOException {
		var image = new BufferedImage(pixels.getWidth(), pixels.getHeight(), BufferedImage.TYPE_INT_ARGB);
		image.setRGB(0, 0, pixels.getWidth(), pixels.getHeight(), pixels.getPixels(), 0, pixels.getWidth());
		try (var output = new ByteArrayOutputStream()) {
			ImageIO.write(image, "png", output);
			return output.toByteArray();
		}
	}

	private static int addTexture(JsonArray textures, Identifier id, byte[] bytes, int width, int height) {
		var texture = new JsonObject();
		texture.addProperty("uuid", UUID.randomUUID().toString());
		texture.addProperty("name", id.toString());
		texture.addProperty("id", Integer.toString(textures.size()));
		texture.addProperty("source", "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes));
		texture.addProperty("uv_width", width);
		texture.addProperty("uv_height", height);
		textures.add(texture);
		return textures.size() - 1;
	}

	private static Map<String, JsonObject> appendModel(JsonObject model, String prefix, Matrix4d placement,
	                                                   int texture, JsonArray elements, JsonArray outliner) {
		var skeleton = LcSkeleton.parse(model.toString());
		var groups = new LinkedHashMap<String, JsonObject>();
		var bones = model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
		for (var entry : bones) {
			var bone = entry.getAsJsonObject();
			var name = bone.get("name").getAsString();
			var group = new JsonObject();
			group.addProperty("name", prefix + name);
			group.addProperty("uuid", UUID.randomUUID().toString());
			group.add("origin", array(placement.transformPosition(bone.has("pivot") ? vector(bone.getAsJsonArray("pivot")) : new Vector3d())));
			group.add("children", new JsonArray());
			groups.put(name, group);
		}

		for (var entry : bones) {
			var bone = entry.getAsJsonObject();
			var name = bone.get("name").getAsString();
			var children = groups.get(name).getAsJsonArray("children");
			if (bone.has("parent")) {
				groups.get(bone.get("parent").getAsString()).getAsJsonArray("children").add(groups.get(name));
			} else {
				outliner.add(groups.get(name));
			}
			if (!bone.has("cubes")) {
				continue;
			}

			var pivot = skeleton.bones().get(name).pivot();
			var matrix = new Matrix4d(placement).scale(16, 16, -16)
					.mul(skeleton.boneMatrix(LcSkeletalPose.empty(), name, LcTransform.identity()))
					.translate(-pivot.x, -pivot.y, -pivot.z).scale(1.0 / 16, 1.0 / 16, -1.0 / 16);
			for (var cube : bone.getAsJsonArray("cubes")) {
				var mesh = mesh(cube.getAsJsonObject(), matrix, texture);
				elements.add(mesh);
				children.add(mesh.get("uuid"));
			}
		}
		return groups;
	}

	private static JsonObject mesh(JsonObject cube, Matrix4d bone, int texture) {
		var origin = vector(cube.getAsJsonArray("origin"));
		var size = vector(cube.getAsJsonArray("size"));
		double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() : 0;
		var matrix = new Matrix4d(bone);
		if (cube.has("rotation")) {
			var pivot = vector(cube.getAsJsonArray("pivot"));
			var rotation = vector(cube.getAsJsonArray("rotation")).mul(Math.PI / 180);
			matrix.translate(pivot).rotateZYX(rotation.z, rotation.y, rotation.x).translate(pivot.negate());
		}
		var mesh = new JsonObject();
		mesh.addProperty("name", "cube");
		mesh.addProperty("type", "mesh");
		mesh.addProperty("uuid", UUID.randomUUID().toString());
		mesh.add("origin", array(new Vector3d()));
		var vertices = new JsonObject();
		for (int index = 0; index < 8; index++) {
			var point = new Vector3d(origin).add((index & 1) == 0 ? -inflate : size.x + inflate,
					(index & 2) == 0 ? -inflate : size.y + inflate,
					(index & 4) == 0 ? -inflate : size.z + inflate);
			vertices.add("v" + index, array(matrix.transformPosition(point)));
		}
		mesh.add("vertices", vertices);
		var faces = new JsonObject();
		String[] names = {"north", "east", "south", "west", "up", "down"};
		int[][] corners = {{0, 2, 3, 1}, {1, 3, 7, 5}, {5, 7, 6, 4}, {4, 6, 2, 0}, {2, 6, 7, 3}, {4, 0, 1, 5}};
		boolean reverseWinding = matrix.determinant3x3() < 0;
		for (int index = 0; index < names.length; index++) {
			var face = new JsonObject();
			var order = new JsonArray();
			var uv = new JsonObject();
			double[] rectangle = uv(cube, names[index], size);
			for (int corner = 0; corner < 4; corner++) {
				var key = "v" + corners[index][corner];
				order.add("v" + corners[index][reverseWinding ? 3 - corner : corner]);
				var point = new JsonArray();
				point.add(rectangle[corner >= 2 ? 2 : 0]);
				point.add(rectangle[corner == 0 || corner == 3 ? 3 : 1]);
				uv.add(key, point);
			}
			face.add("vertices", order);
			face.add("uv", uv);
			if (texture >= 0) {
				face.addProperty("texture", texture);
			}
			faces.add(names[index], face);
		}
		mesh.add("faces", faces);
		return mesh;
	}

	private static double[] uv(JsonObject cube, String face, Vector3d size) {
		if (!cube.has("uv")) {
			return new double[]{0, 0, 0, 0};
		}
		var definition = cube.get("uv");
		if (definition.isJsonObject()) {
			var entry = definition.getAsJsonObject().getAsJsonObject(face);
			if (entry == null) {
				return new double[]{0, 0, 0, 0};
			}
			var start = entry.getAsJsonArray("uv");
			var extent = entry.getAsJsonArray("uv_size");
			return new double[]{start.get(0).getAsDouble(), start.get(1).getAsDouble(),
					start.get(0).getAsDouble() + extent.get(0).getAsDouble(),
					start.get(1).getAsDouble() + extent.get(1).getAsDouble()};
		}
		double startU = definition.getAsJsonArray().get(0).getAsDouble();
		double startV = definition.getAsJsonArray().get(1).getAsDouble();
		double[] rectangle = switch (face) {
			case "west" -> new double[]{0, size.z, size.z, size.z + size.y};
			case "north" -> new double[]{size.z, size.z, size.z + size.x, size.z + size.y};
			case "east" -> new double[]{size.z + size.x, size.z, 2 * size.z + size.x, size.z + size.y};
			case "south" -> new double[]{2 * size.z + size.x, size.z, 2 * (size.z + size.x), size.z + size.y};
			case "up" -> new double[]{size.z, 0, size.z + size.x, size.z};
			default -> new double[]{size.z + size.x, size.z, size.z + 2 * size.x, 0};
		};
		for (int index = 0; index < 4; index++) {
			rectangle[index] += index % 2 == 0 ? startU : startV;
		}
		if (cube.has("mirror") && cube.get("mirror").getAsBoolean()) {
			double previous = rectangle[0];
			rectangle[0] = rectangle[2];
			rectangle[2] = previous;
		}
		return rectangle;
	}

	private static Vector3d vector(JsonArray values) {
		return new Vector3d(values.get(0).getAsDouble(), values.get(1).getAsDouble(), values.get(2).getAsDouble());
	}

	private static JsonArray array(Vector3d value) {
		var result = new JsonArray();
		result.add(value.x);
		result.add(value.y);
		result.add(value.z);
		return result;
	}

	public record Part(String bone, Identifier model, Identifier displayModel, Identifier texture, String context) {
	}
}
