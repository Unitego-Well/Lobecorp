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
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.mixin.minecraft.client.ItemRenderLayerAccessor;
import org.unitego.lobecorp.mixin.minecraft.client.ItemStackRenderStateAccessor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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
		var groups = LcBlockbenchGeometry.appendPlayer(playerJson, skin, elements, outliner);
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
			transform.mul(display(part.displayModel(), part.context()));
			appendGeo(part.model(), part.texture(), "part_" + textures.size() + "_", transform,
					elements, textures, parent.getAsJsonArray("children"));
		}

		document.add("elements", elements);
		document.add("outliner", outliner);
		document.add("textures", textures);
		var directory = Minecraft.getInstance().gameDirectory.toPath().resolve("exports/lobecorp/player");
		Files.createDirectories(directory);
		var path = directory.resolve(name + ".bbmodel");
		var temporary = Files.createTempFile(directory, name + "-", ".tmp");
		try {
			try (var writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
				new GsonBuilder().setPrettyPrinting().create().toJson(document, writer);
			}
			Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException | RuntimeException | Error failure) {
			try {
				Files.deleteIfExists(temporary);
			} catch (IOException cleanupFailure) {
				failure.addSuppressed(cleanupFailure);
			}
			throw failure;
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
				appendGeo(model, texture, prefix, placement, elements, textures, children);
			} else if (access.lobecorp$getSpecialRenderer() == null) {
				appendQuads(layer.prepareQuadList(), prefix, placement, elements, children, textures, spriteTextures);
			} else {
				throw new IllegalArgumentException("当前特殊渲染器无法导出：" + BuiltInRegistries.ITEM.getKey(stack.getItem()));
			}
		}
	}

	private static Matrix4d handPlacement(Vector3d armPivot, LcPlayerRig rig, boolean left) {
		return LcBlockbenchGeometry.renderToPlayer(armPivot).mul(rig.grip(left));
	}

	private static void appendGeo(Identifier model, Identifier texture, String prefix, Matrix4d placement,
	                              JsonArray elements, JsonArray textures, JsonArray children) throws IOException {
		int textureIndex = addTexture(textures, texture);
		var image = textures.get(textureIndex).getAsJsonObject();
		LcBlockbenchGeometry.appendGeo(LcGeckoResources.model(model), prefix, placement.translate(0.5, 0.51, 0.5),
				textureIndex, image.get("uv_width").getAsDouble(), image.get("uv_height").getAsDouble(),
				elements, children);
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
		var origin = placement.getTranslation(new Vector3d());
		mesh.add("origin", array(origin));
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
				vertices.add(key, array(placement.transformPosition(new Vector3d(quad.position(vertex))).sub(origin)));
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
