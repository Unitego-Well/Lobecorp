package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.unitego.lobecorp.api.DangerLevel;

public interface IContainmentDoorBlock {
	boolean formsClosedBoundary(BlockState state);

	Direction outsideFacing(BlockState state);

	DangerLevel securityRating(BlockState state);

	boolean isOpen(BlockState state);

	boolean isLocked(BlockState state);
}
