package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;

import java.util.Set;

public interface IContainmentDoorBlock {
	boolean formsClosedBoundary(BlockState state);

	Direction outsideFacing(BlockState state);

	DangerLevel securityRating(BlockState state);

	boolean isOpen(BlockState state);

	boolean isLocked(BlockState state);

	default BlockPos resolveControllerPos(BlockGetter level, BlockPos position, BlockState state) {
		return position;
	}

	default AABB occupancyBounds(BlockGetter level, BlockPos position, BlockState state) {
		return new AABB(position);
	}

	default Set<BlockPos> sampledParts(BlockGetter level, BlockPos position, BlockState state) {
		return Set.of(position);
	}

	default boolean formsClosedBoundary(BlockGetter level, BlockPos position, BlockState state) {
		return formsClosedBoundary(state);
	}

	default boolean isOpen(BlockGetter level, BlockPos position, BlockState state) {
		return isOpen(state);
	}

	default Direction outsideFacing(BlockGetter level, BlockPos position, BlockState state) {
		return outsideFacing(state);
	}

	default DangerLevel securityRating(BlockGetter level, BlockPos position, BlockState state) {
		return securityRating(state);
	}

	default int maxDurability() {
		return 100;
	}

	default AirtightDoorBlock.Lamp lamp(BlockState state) {
		return AirtightDoorBlock.Lamp.STANDBY;
	}

	default void setOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {}

	default void updateAccess(ServerLevel level, BlockPos position, BlockState state, boolean locked, AirtightDoorBlock.Lamp lamp) {}

	default boolean tryEmployeePass(ServerLevel level, BlockPos position, BlockState state, FacilityEmployee employee) {
		return false;
	}

	default void finishEmployeePass(ServerLevel level, BlockPos position, BlockState state) {}
}
