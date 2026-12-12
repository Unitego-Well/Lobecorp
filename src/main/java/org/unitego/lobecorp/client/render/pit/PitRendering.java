package org.unitego.lobecorp.client.render.pit;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.render.IrisRenderBridge;
import org.unitego.lobecorp.client.render.VisualShrink;
import org.unitego.lobecorp.client.render.WorldEffectGeometry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PitRendering {
	public static final int DEFAULT_WALL_COLOR = 0xFF000000;
	public static final ContextKey<EntityBores> ENTITY_BORES = new ContextKey<>(Lobecorp.id("pit_entity_bores"));
	private static final Map<BlockPos, List<BlockPit>> BLOCKS = new HashMap<>();
	private static final Map<Integer, List<Hole>> ENTITIES = new HashMap<>();
	private static List<BlockFrame> blockFrames = List.of();
	private static List<EntityBores> entityFrames = List.of();

	public static void block(ClientLevel level, BlockPos pos, Vec3 origin, Vec3 axis, double radius, long expiresAt) {
		block(level, pos, origin, axis, radius, expiresAt, DEFAULT_WALL_COLOR);
	}

	public static void block(ClientLevel level, BlockPos pos, Vec3 origin, Vec3 axis, double radius, long expiresAt, int color) {
		var state = level.getBlockState(pos);
		if (!state.isAir()) {
			BLOCKS.computeIfAbsent(pos.immutable(), _ -> new ArrayList<>())
					.add(new BlockPit(state, new Hole(origin, axis.normalize(), radius, expiresAt, color)));
		}
	}

	public static void entity(int id, Vec3 origin, Vec3 axis, double radius, long expiresAt) {
		entity(id, origin, axis, radius, expiresAt, DEFAULT_WALL_COLOR);
	}

	public static void entity(int id, Vec3 origin, Vec3 axis, double radius, long expiresAt, int color) {
		ENTITIES.computeIfAbsent(id, _ -> new ArrayList<>()).add(new Hole(origin, axis.normalize(), radius, expiresAt, color));
	}

	public static void tick(ClientLevel level) {
		long now = level.getGameTime();
		BLOCKS.entrySet().removeIf(entry -> {
			var pos = entry.getKey();
			if (!level.hasChunkAt(pos)) {
				return true;
			}
			var state = level.getBlockState(pos);
			entry.getValue().removeIf(pit -> pit.state != state || pit.hole.expiresAt <= now);
			return entry.getValue().isEmpty();
		});
		ENTITIES.values().removeIf(holes -> {
			holes.removeIf(hole -> hole.expiresAt <= now);
			return holes.isEmpty();
		});
	}

	public static void clear() {
		BLOCKS.clear();
		ENTITIES.clear();
		blockFrames = List.of();
		entityFrames = List.of();
		PitTerrainMask.clearFrame();
	}

	public static void extractEntity(Entity entity, EntityRenderState state) {
		if (ENTITIES.isEmpty()) {
			return;
		}

		var holes = ENTITIES.get(entity.getId());
		if (state instanceof LivingEntityRenderState living && holes != null && !state.isInvisible) {
			state.setRenderData(ENTITY_BORES, new EntityBores(List.copyOf(holes), living.bodyRot * Mth.DEG_TO_RAD,
					entity.level().getGameTime() + partialTick()));
		}
	}

	public static void prepareEntity(EntityRenderState state, Vec3 position) {
		var cuts = state.getRenderData(ENTITY_BORES);
		if (cuts != null) {
			cuts.prepare(position);
		}
	}

	public static void extract(ExtractLevelRenderStateEvent event) {
		if (BLOCKS.isEmpty() || !IrisRenderBridge.supportsTerrainPitMask()) {
			PitTerrainMask.clearFrame();
			blockFrames = List.of();
		} else {
			blockFrames = extractBlocks(event);
		}

		if (ENTITIES.isEmpty()) {
			entityFrames = List.of();
			return;
		}

		var entities = new ArrayList<EntityBores>();
		for (var state : event.getRenderState().entityRenderStates) {
			var cuts = state.getRenderData(ENTITY_BORES);
			if (cuts != null) {
				entities.add(cuts);
			}
		}
		entityFrames = List.copyOf(entities);
	}

	private static List<BlockFrame> extractBlocks(ExtractLevelRenderStateEvent event) {
		var level = event.getLevel();
		double now = level.getGameTime() + partialTick();
		var camera = event.getCamera().position();
		var masks = new ArrayList<PitTerrainMask.Cell>();
		for (var entry : BLOCKS.entrySet()) {
			var pos = entry.getKey();
			if (!level.hasChunkAt(pos)) {
				continue;
			}

			var state = level.getBlockState(pos);
			var bores = entry.getValue().stream().filter(pit -> pit.state == state && pit.hole.expiresAt > now)
					.map(pit -> pit.hole.bore(now, pit.hole.origin, pit.hole.axis)).toList();
			if (!bores.isEmpty()) {
				var relative = Vec3.atLowerCornerOf(pos).subtract(camera);
				masks.add(new PitTerrainMask.Cell(pos, relative, bores));
			}
		}

		var frames = new ArrayList<BlockFrame>();
		for (var cell : PitTerrainMask.frame(camera, masks)) {
			var pos = cell.pos();
			var state = level.getBlockState(pos);
			var offset = state.getOffset(pos);
			var walls = new ArrayList<PitBore.Wall>();
			for (var bounds : state.getShape(level, pos).toAabbs()) {
				var adjusted = bounds.move(offset);
				for (var bore : cell.bores()) {
					walls.addAll(bore.walls(adjusted, cell.bores()));
				}
			}
			frames.add(new BlockFrame(cell.relative(), walls));
		}
		return List.copyOf(frames);
	}

	public static void render(@Nullable Matrix4fc view) {
		var blocks = PitTerrainMask.drewMaskedTerrain() ? blockFrames : List.<BlockFrame>of();
		if (IrisRenderBridge.shadowPass() || blocks.isEmpty() && entityFrames.isEmpty()) {
			return;
		}
		WorldEffectGeometry.draw(view, false, output -> {
			for (var frame : blocks) {
				drawWalls(output, frame.walls, frame.relative);
			}
			for (var cuts : entityFrames) {
				drawWalls(output, cuts.walls, Vec3.ZERO);
			}
		});
	}

	private static void drawWalls(VertexConsumer output, List<PitBore.Wall> walls, Vec3 offset) {
		for (var wall : walls) {
			var vertices = wall.vertices();
			for (int index = 1; index + 1 < vertices.size(); index++) {
				wallVertex(output, wall, vertices.getFirst(), offset);
				wallVertex(output, wall, vertices.get(index), offset);
				wallVertex(output, wall, vertices.get(index + 1), offset);
				wallVertex(output, wall, vertices.get(index + 1), offset);
			}
		}
	}

	private static void wallVertex(VertexConsumer output, PitBore.Wall wall, Vec3 point, Vec3 offset) {
		int base = wall.color() == DEFAULT_WALL_COLOR ? 0xFF191B22 : wall.color();
		WorldEffectGeometry.vertex(output, point.add(offset), ARGB.scaleRGB(base, wall.shadeAt(point)));
	}

	private static float partialTick() {
		return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	private record Hole(Vec3 origin, Vec3 axis, double radius, long expiresAt, int color) {
		private PitBore bore(double now, Vec3 position, Vec3 direction) {
			return new PitBore(position, direction, radius * VisualShrink.scale(expiresAt - now), color);
		}
	}

	private record BlockPit(BlockState state, Hole hole) {
	}

	private record BlockFrame(Vec3 relative, List<PitBore.Wall> walls) {
	}

	public static class EntityBores {
		private final List<Hole> holes;
		private final float yaw;
		private final double now;
		private final List<PitBore.Wall> walls = new ArrayList<>();
		private List<PitBore> bores = List.of();

		private EntityBores(List<Hole> holes, float yaw, double now) {
			this.holes = holes;
			this.yaw = yaw;
			this.now = now;
		}

		private void prepare(Vec3 position) {
			walls.clear();
			bores = holes.stream().filter(hole -> hole.expiresAt > now)
					.map(hole -> hole.bore(now, position.add(hole.origin.yRot(-yaw)), hole.axis.yRot(-yaw))).toList();
		}

		public List<PitBore> bores() {
			return bores;
		}

		public void addWalls(List<PitBore.Wall> faces) {
			walls.addAll(faces);
		}
	}
}
