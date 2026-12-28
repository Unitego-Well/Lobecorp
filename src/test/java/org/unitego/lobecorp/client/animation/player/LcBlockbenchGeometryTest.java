package org.unitego.lobecorp.client.animation.player;

import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4d;
import org.joml.Vector2d;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LcBlockbenchGeometryTest {
	@Test
	public void playerRetainsNativeBedrockBoundsAndHandLocators() throws IOException {
		var elements = new JsonArray();
		var groups = LcBlockbenchGeometry.appendPlayer(
				resource("/data/lobecorp/geckolib/models/entity/player/player.geo.json"), 0, elements, new JsonArray());
		assertArrayEquals(new double[]{5, 22, 0}, values(groups.get("right_arm").getAsJsonArray("origin")));
		assertArrayEquals(new double[]{-5, 22, 0}, values(groups.get("left_arm").getAsJsonArray("origin")));
		var hand = groups.get("right_item");
		assertArrayEquals(new double[]{6, 14.25, -2}, values(hand.getAsJsonArray("origin")));
		assertEquals(1, hand.getAsJsonArray("children").size());
		var locatorId = hand.getAsJsonArray("children").get(0).getAsString();
		var locator = elements.asList().stream().map(element -> element.getAsJsonObject())
				.filter(element -> element.get("uuid").getAsString().equals(locatorId)).findFirst().orElseThrow();
		assertEquals("locator", locator.get("type").getAsString());
		assertArrayEquals(new double[]{6, 14.25, -2}, values(locator.getAsJsonArray("position")));
		var arm = elements.asList().stream().map(element -> element.getAsJsonObject())
				.filter(element -> element.get("name").getAsString().equals("right_arm")).findFirst().orElseThrow();
		assertArrayEquals(new double[]{4, 12, -2}, values(arm.getAsJsonArray("from")));
		assertArrayEquals(new double[]{8, 24, 2}, values(arm.getAsJsonArray("to")));
		assertArrayEquals(new double[]{40, 16}, values(arm.getAsJsonArray("uv_offset")));
	}

	@Test
	public void bedrockFaceRotationsAndMirroredPivotsMatchNativeImport() {
		var source = JsonParser.parseString("""
				{"minecraft:geometry":[{"bones":[{"name":"root","pivot":[2,4,-6],"rotation":[10,20,30],"mirror":true,
				"cubes":[{"origin":[1,2,-3],"size":[2,3,4],"pivot":[3,4,5],"rotation":[15,25,35],
				"uv":{"up":{"uv":[2,3],"uv_size":[4,5],"uv_rotation":90}}}]}]}]}
				""").getAsJsonObject();
		var elements = new JsonArray();
		var groups = LcBlockbenchGeometry.appendPlayer(source, 1, elements, new JsonArray());
		assertArrayEquals(new double[]{-2, 4, -6}, values(groups.get("root").getAsJsonArray("origin")));
		assertArrayEquals(new double[]{-10, -20, 30}, values(groups.get("root").getAsJsonArray("rotation")));
		var cube = elements.get(0).getAsJsonObject();
		assertArrayEquals(new double[]{-3, 2, -3}, values(cube.getAsJsonArray("from")));
		assertArrayEquals(new double[]{-1, 5, 1}, values(cube.getAsJsonArray("to")));
		assertArrayEquals(new double[]{-3, 4, 5}, values(cube.getAsJsonArray("origin")));
		assertArrayEquals(new double[]{-15, -25, 35}, values(cube.getAsJsonArray("rotation")));
		assertTrue(cube.get("mirror_uv").getAsBoolean());
		var faces = cube.getAsJsonObject("faces");
		var up = faces.getAsJsonObject("up");
		assertArrayEquals(new double[]{6, 8, 2, 3}, values(up.getAsJsonArray("uv")));
		assertEquals(90, up.get("rotation").getAsInt());
		assertTrue(faces.getAsJsonObject("north").get("texture").isJsonNull());
	}

	@Test
	public void mimicryUsesBakedPivotAndFaceUvsUnderHandTransform() throws IOException {
		var source = resource("/assets/ego_equipment/geckolib/models/weapon/mimicry_weapon.geo.json");
		var model = Geometry.GSON.fromJson(source, Geometry.class)
				.bake(Identifier.fromNamespaceAndPath("ego_equipment", "weapon/mimicry_weapon"));
		var placement = LcBlockbenchGeometry.renderToPlayer(new Vector3d(5, 22, 0));
		assertEquals(new Vector3d(4, 20, -3), placement.transformPosition(new Vector3d(1, 2, -3).div(16)));
		var outliner = new JsonArray();
		var elements = new JsonArray();
		LcBlockbenchGeometry.appendGeo(model, "right_", placement, 1, 48, 48, elements, outliner);
		assertEquals(18, elements.size());
		assertArrayEquals(new double[]{5, 8, 0}, values(outliner.get(0).getAsJsonObject().getAsJsonArray("origin")));
		var cube = elements.get(0).getAsJsonObject();
		assertEquals("cube", cube.get("type").getAsString());
		var face = cube.getAsJsonObject("faces").getAsJsonObject("east");
		assertEquals(1, face.get("texture").getAsInt());
		assertEquals(4, face.getAsJsonArray("uv").size());
		var mirrored = new JsonArray();
		LcBlockbenchGeometry.appendGeo(model, "left_", new Matrix4d(placement).scale(-1, 1, 1), 1, 48, 48,
				mirrored, new JsonArray());
		assertEquals(1, mirrored.get(0).getAsJsonObject().getAsJsonObject("faces")
				.getAsJsonObject("west").get("texture").getAsInt());
	}

	@Test
	public void bakedFacePreservesRectangularUvAndRejectsSlantedGeometry() {
		var positions = new Vector3d[]{new Vector3d(0, 2, 0), new Vector3d(1, 2, 0),
				new Vector3d(0, 0, 0), new Vector3d(1, 0, 0)};
		var uv = new Vector2d[]{new Vector2d(2, 3), new Vector2d(6, 3), new Vector2d(2, 9), new Vector2d(6, 9)};
		var face = new LcBlockbenchGeometry.CubeFace("south", positions, uv, 2);
		var cube = LcBlockbenchGeometry.editableCube("item", new Matrix4d(), new Vector3d(), List.of(face));
		assertEquals("cube", cube.get("type").getAsString());
		assertArrayEquals(new double[]{2, 3, 6, 9}, values(cube.getAsJsonObject("faces")
				.getAsJsonObject("south").getAsJsonArray("uv")));
		positions[3].z = 0.5;
		assertThrows(IllegalArgumentException.class,
				() -> LcBlockbenchGeometry.editableCube("item", new Matrix4d(), new Vector3d(), List.of(face)));
	}

	private static JsonObject resource(String name) throws IOException {
		try (var reader = new InputStreamReader(Objects.requireNonNull(LcBlockbenchGeometryTest.class.getResourceAsStream(name)),
				StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static double[] values(JsonArray array) {
		var result = new double[array.size()];
		for (int index = 0; index < result.length; index++) {
			result[index] = array.get(index).getAsDouble();
		}
		return result;
	}
}
