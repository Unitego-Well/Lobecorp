package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class ContainmentRoomSnapshot {
	private final ContainmentRoomStatus status;
	private final Optional<AABB> interiorBounds;
	private final int interiorVolume;
	private final double stability;
	private final Set<BlockPos> boundaryDoors;
	private final Set<BlockPos> suppressors;
	private final Set<BlockPos> interiorPositions;
	private final Set<BlockPos> sampledPositions;
	private final Set<ChunkPos> involvedChunks;
	private final long sampledGameTime;

	public ContainmentRoomSnapshot(ContainmentRoomStatus status, Optional<AABB> interiorBounds, int interiorVolume,
	                               double stability, Set<BlockPos> boundaryDoors, Set<BlockPos> interiorPositions,
	                               Set<BlockPos> sampledPositions,
	                               long sampledGameTime) {
		this(status, interiorBounds, interiorVolume, stability, boundaryDoors, interiorPositions, sampledPositions, sampledGameTime, Set.of());
	}

	public ContainmentRoomSnapshot(ContainmentRoomStatus status, Optional<AABB> interiorBounds, int interiorVolume,
	                               double stability, Set<BlockPos> boundaryDoors, Set<BlockPos> interiorPositions,
	                               Set<BlockPos> sampledPositions, long sampledGameTime, Set<BlockPos> suppressors) {
		this.status = status;
		this.interiorBounds = interiorBounds;
		this.interiorVolume = interiorVolume;
		this.stability = stability;
		this.boundaryDoors = Set.copyOf(boundaryDoors);
		this.suppressors = Set.copyOf(suppressors);
		this.interiorPositions = Set.copyOf(interiorPositions);
		this.sampledPositions = Set.copyOf(sampledPositions);
		this.involvedChunks = sampledPositions.stream().map(ChunkPos::containing).collect(Collectors.toUnmodifiableSet());
		this.sampledGameTime = sampledGameTime;
	}

	public ContainmentRoomStatus status() {
		return status;
	}

	public Optional<AABB> interiorBounds() {
		return interiorBounds;
	}

	public int interiorVolume() {
		return interiorVolume;
	}

	public double stability() {
		return stability;
	}

	public double stabilityPenalty() {
		return 1 - stability;
	}

	public Set<BlockPos> boundaryDoors() {
		return boundaryDoors;
	}

	public Set<BlockPos> suppressors() {
		return suppressors;
	}

	public Set<BlockPos> sampledPositions() {
		return sampledPositions;
	}

	public Set<BlockPos> interiorPositions() {
		return interiorPositions;
	}

	public Set<ChunkPos> involvedChunks() {
		return involvedChunks;
	}

	public long sampledGameTime() {
		return sampledGameTime;
	}
}
