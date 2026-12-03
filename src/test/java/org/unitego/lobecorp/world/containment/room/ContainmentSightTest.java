package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.world.block.LcBlocks;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainmentSightTest {
	@Test
	void allowedSideUsesHorizontalOffsetRegardlessOfEyeHeight() {
		var window = BlockPos.ZERO;
		assertTrue(ContainmentSight.allows(new Vec3(.5, 12, .499), window, Direction.NORTH));
		assertFalse(ContainmentSight.allows(new Vec3(.5, -8, .501), window, Direction.NORTH));
		assertFalse(ContainmentSight.allows(new Vec3(.5, 1, .5), window, Direction.NORTH));
	}

	@Test
	void allowedRayStillHitsTheWallAndReverseRayStopsAtWindow() {
		var level = new BlocksView();
		level.states.put(BlockPos.ZERO, LcBlocks.BLAST_OBSERVATION_WINDOW.get().defaultBlockState()
				.setValue(ObservationWindowBlock.FACING, Direction.NORTH));
		var north = new Vec3(.5, .5, -1.5);
		var south = new Vec3(.5, .5, 2.5);
		var forward = new ClipContext(north, south, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
		var reverse = new ClipContext(south, north, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty());
		assertEquals(HitResult.Type.MISS, ContainmentSight.clip(level, forward).getType());
		assertEquals(HitResult.Type.BLOCK, ContainmentSight.clip(level, reverse).getType());
		var wall = BlockPos.ZERO.south();
		level.states.put(wall, Blocks.STONE.defaultBlockState());
		assertEquals(wall, ContainmentSight.clip(level, forward).getBlockPos());
		assertEquals(BlockPos.ZERO, level.clip(forward).getBlockPos());
	}

	private static final class BlocksView implements BlockGetter {
		private final Map<BlockPos, BlockState> states = new HashMap<>();

		@Override
		public BlockEntity getBlockEntity(BlockPos position) {
			return null;
		}

		@Override
		public BlockState getBlockState(BlockPos position) {
			return states.getOrDefault(position, Blocks.AIR.defaultBlockState());
		}

		@Override
		public FluidState getFluidState(BlockPos position) {
			return getBlockState(position).getFluidState();
		}

		@Override
		public int getHeight() {
			return 256;
		}

		@Override
		public int getMinY() {
			return -64;
		}
	}
}
