package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ContainmentSight {
	private ContainmentSight() {}

	public static boolean allows(Vec3 observer, BlockPos window, Direction facing) {
		var center = window.getCenter();
		return (observer.x - center.x) * facing.getStepX() + (observer.z - center.z) * facing.getStepZ() > 0;
	}

	public static BlockHitResult clip(BlockGetter level, Vec3 from, Vec3 to, ClipContext.Block block,
	                                  ClipContext.Fluid fluid, Entity observer) {
		return clip(level, new ClipContext(from, to, block, fluid, observer));
	}

	public static BlockHitResult clip(BlockGetter level, ClipContext original) {
		return level.clip(new ClipContext(original.getFrom(), original.getTo(), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, CollisionContext.empty()) {
			@Override
			public VoxelShape getBlockShape(BlockState state, BlockGetter world, BlockPos position) {
				if (state.getBlock() instanceof ObservationWindowBlock) {
					return allows(original.getFrom(), position, state.getValue(ObservationWindowBlock.FACING))
							? Shapes.empty() : Shapes.block();
				}
				return original.getBlockShape(state, world, position);
			}

			@Override
			public VoxelShape getFluidShape(FluidState fluid, BlockGetter world, BlockPos position) {
				return original.getFluidShape(fluid, world, position);
			}
		});
	}
}
