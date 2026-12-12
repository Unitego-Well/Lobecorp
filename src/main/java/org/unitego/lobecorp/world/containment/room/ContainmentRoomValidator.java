package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.config.server.ContainmentConfig;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class ContainmentRoomValidator {
	private static final Direction[] NEIGHBORS = Direction.values();
	private static final int MAX_INTERIOR_VOLUME = 32 * 32 * 32;
	private static final int MAX_SAMPLED_BLOCKS = 8 * MAX_INTERIOR_VOLUME + 1;
	private static final double BLAST_RESISTANCE_PER_LEVEL = 2;

	public static ContainmentRoomSnapshot validate(ServerLevel level, BlockPos interiorSeed, DangerLevel requiredRating) {
		return new Scan(level, requiredRating).scan(interiorSeed.immutable());
	}

	private static class Scan {
		private final ServerLevel level;
		private final int requiredRating;
		private final int maxWidth = ContainmentConfig.MAX_ROOM_WIDTH.get();
		private final int maxLength = ContainmentConfig.MAX_ROOM_LENGTH.get();
		private final int maxHeight = ContainmentConfig.MAX_ROOM_HEIGHT.get();
		private final int volumeBudget = Math.min(MAX_INTERIOR_VOLUME, maxWidth * maxLength * maxHeight);
		private final int nodeBudget = Math.min(MAX_SAMPLED_BLOCKS, 8 * volumeBudget + 1);
		private final ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
		private final Set<BlockPos> sampled = new HashSet<>();
		private final Set<BlockPos> dependencies = new HashSet<>();
		private final Set<BlockPos> interior = new HashSet<>();
		private final Map<BlockPos, Direction> doors = new HashMap<>();
		private final Set<BlockPos> suppressors = new HashSet<>();
		private boolean uncertainBoundary;
		private double stability = 1;
		private AABB bounds;

		private Scan(ServerLevel level, DangerLevel requiredRating) {
			this.level = level;
			this.requiredRating = requiredRating.getLevelValue();
		}

		private ContainmentRoomSnapshot scan(BlockPos interiorSeed) {
			frontier.add(interiorSeed);
			sampled.add(interiorSeed);
			while (!frontier.isEmpty()) {
				var position = frontier.removeFirst();
				if (level.isOutsideBuildHeight(position)) {
					return snapshot(ContainmentRoomStatus.UNSEALED);
				}
				if (!level.isLoaded(position)) {
					return snapshot(ContainmentRoomStatus.PENDING_VERIFICATION);
				}

				var state = level.getBlockState(position);
				if (!position.equals(interiorSeed) && acceptBoundary(position, state)) {
					if (uncertainBoundary) {
						return snapshot(ContainmentRoomStatus.PENDING_VERIFICATION);
					}
					continue;
				}
				if (position.equals(interiorSeed) && (state.getBlock() instanceof IContainmentDoorBlock
						|| state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, position))) {
					return snapshot(ContainmentRoomStatus.UNSEALED);
				}

				if (interior.size() >= volumeBudget) {
					return snapshot(ContainmentRoomStatus.UNSEALED);
				}

				interior.add(position);
				var cell = new AABB(position);
				bounds = bounds == null ? cell : bounds.minmax(cell);
				for (var direction : NEIGHBORS) {
					var neighbor = position.relative(direction);
					if (sampled.add(neighbor)) {
						if (!level.isOutsideBuildHeight(neighbor) && !level.isLoaded(neighbor)) {
							return snapshot(ContainmentRoomStatus.PENDING_VERIFICATION);
						}
						if (sampled.size() > nodeBudget) {
							return snapshot(ContainmentRoomStatus.UNSEALED);
						}

						frontier.addLast(neighbor);
					}
				}
			}

			return checkEnclosure();
		}

		private boolean acceptBoundary(BlockPos position, BlockState state) {
			if (state.getBlock() instanceof IContainmentDoorBlock door) {
				var controller = door.resolveControllerPos(level, position, state);
				if (!level.isLoaded(controller)) {
					dependencies.add(controller);
					uncertainBoundary = true;
					return true;
				}
				var parts = door.sampledParts(level, position, state);
				dependencies.addAll(parts);
				if (parts.stream().anyMatch(part -> !level.isLoaded(part))
						|| state.getBlock() instanceof CustomDoorNodeBlock && state.getValue(CustomDoorNodeBlock.NODE)
						&& (!(level.getBlockEntity(position) instanceof CustomDoorNodeBlockEntity node) || node.frame().isEmpty())) {
					uncertainBoundary = true;
					return true;
				}
				if (!door.formsClosedBoundary(level, position, state) || door.isOpen(level, position, state)) {
					return false;
				}

				doors.put(position, door.outsideFacing(level, position, state));
				stability = Math.min(stability, (double) door.securityRating(level, position, state).getLevelValue() / requiredRating);
				return true;
			}

			if (!state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, position)) {
				return false;
			}
			if (state.getBlock() instanceof QliphothSuppressorBlock) {
				suppressors.add(position);
			}

			double hardness = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, position);
			double blastResistance = state.getBlock().getExplosionResistance();
			double hardnessRatio = hardness < 0 ? 1 : hardness / requiredRating;
			double blastRatio = blastResistance / (BLAST_RESISTANCE_PER_LEVEL * requiredRating);
			stability = Math.max(0, Math.min(stability, Math.min(hardnessRatio, blastRatio)));
			return true;
		}

		private ContainmentRoomSnapshot checkEnclosure() {
			boolean hasPassage = false;
			for (var entry : doors.entrySet()) {
				var facing = entry.getValue();
				if (!facing.getAxis().isHorizontal()) {
					return snapshot(ContainmentRoomStatus.UNSEALED);
				}

				var inside = entry.getKey().relative(facing.getOpposite());
				var outside = entry.getKey().relative(facing);
				if (interior.contains(outside)) {
					return snapshot(ContainmentRoomStatus.UNSEALED);
				}
				if (interior.contains(inside)) {
					sampled.add(outside);
					if (!level.isLoaded(outside)) {
						return snapshot(ContainmentRoomStatus.PENDING_VERIFICATION);
					}
					if (sampled.size() > nodeBudget) {
						return snapshot(ContainmentRoomStatus.UNSEALED);
					}

					var exterior = level.getBlockState(outside);
					hasPassage |= !exterior.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, outside);
				}
			}

			if (!hasPassage) {
				return snapshot(ContainmentRoomStatus.UNSEALED);
			}
			if (!validDimensions()) {
				return snapshot(ContainmentRoomStatus.INVALID_DIMENSIONS);
			}

			return snapshot(stability < 1 ? ContainmentRoomStatus.SEALED_UNSTABLE : ContainmentRoomStatus.SEALED_STABLE);
		}

		private boolean validDimensions() {
			if (bounds == null) {
				return false;
			}

			int minWidth = ContainmentConfig.MIN_ROOM_WIDTH.get();
			int minLength = ContainmentConfig.MIN_ROOM_LENGTH.get();
			int minHeight = ContainmentConfig.MIN_ROOM_HEIGHT.get();
			double width = bounds.getXsize();
			double length = bounds.getZsize();
			double height = bounds.getYsize();
			return height >= minHeight && height <= maxHeight
					&& (width >= minWidth && width <= maxWidth && length >= minLength && length <= maxLength
					|| length >= minWidth && length <= maxWidth && width >= minLength && width <= maxLength);
		}

		private ContainmentRoomSnapshot snapshot(ContainmentRoomStatus status) {
			double score = switch (status) {
				case SEALED_STABLE, SEALED_UNSTABLE -> stability;
				default -> 0;
			};
			sampled.addAll(dependencies);
			return new ContainmentRoomSnapshot(status, Optional.ofNullable(bounds), interior.size(),
					score, doors.keySet(), interior, sampled, level.getGameTime(), suppressors);
		}
	}
}
