package org.unitego.lobecorp.world.item.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.room.ContainmentGateBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentGatePartBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

public final class ContainmentGateBlockItem extends BlockItem {
	private static final int TRANSACTION_FLAGS = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE
			| Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_SUPPRESS_DROPS;

	public ContainmentGateBlockItem(ContainmentGateBlock block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		var stack = context.getItemInHand();
		var supplied = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
		if (supplied.isEmpty()) {
			return super.place(context);
		}
		var constrained = supplied.with(ContainmentGateBlock.HALF, DoubleBlockHalf.LOWER)
				.with(ContainmentGateBlock.LARGE, true);
		stack.set(DataComponents.BLOCK_STATE, constrained);
		try {
			return super.place(context);
		} finally {
			if (!stack.isEmpty()) {
				stack.set(DataComponents.BLOCK_STATE, supplied);
			}
		}
	}

	@Override
	protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
		var initial = getBlock().getStateForPlacement(context);
		if (initial == null) {
			var level = context.getLevel();
			var anchor = context.getClickedPos();
			initial = getBlock().defaultBlockState().setValue(ContainmentGateBlock.FACING, context.getHorizontalDirection())
					.setValue(ContainmentGateBlock.HINGE, fallbackHinge(context))
					.setValue(ContainmentGateBlock.POWERED, level.hasNeighborSignal(anchor) || level.hasNeighborSignal(anchor.above()));
		}
		var state = context.getItemInHand().getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).apply(initial)
				.setValue(ContainmentGateBlock.HALF, DoubleBlockHalf.LOWER).setValue(ContainmentGateBlock.LARGE, true);
		return canPlace(context, state) ? state : null;
	}

	private static DoorHingeSide fallbackHinge(BlockPlaceContext context) {
		var origin = context.getClickedPos();
		var facing = context.getHorizontalDirection();
		var left = origin.relative(facing.getCounterClockWise());
		var right = origin.relative(facing.getClockWise());
		int balance = support(context, right) + support(context, right.above())
				- support(context, left) - support(context, left.above());
		boolean doorLeft = lowerDoor(context, left);
		boolean doorRight = lowerDoor(context, right);
		if (doorLeft && !doorRight || balance > 0) {
			return DoorHingeSide.RIGHT;
		}
		if (doorRight && !doorLeft || balance < 0) {
			return DoorHingeSide.LEFT;
		}
		var click = context.getClickLocation();
		double offset = facing.getAxis() == Direction.Axis.X ? click.z - origin.getZ() : click.x - origin.getX();
		boolean rightClick = switch (facing) {
			case NORTH, EAST -> offset > .5;
			case SOUTH, WEST -> offset < .5;
			default -> false;
		};
		return rightClick ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
	}

	private static int support(BlockPlaceContext context, BlockPos position) {
		return loadedState(context, position).isCollisionShapeFullBlock(context.getLevel(), position) ? 1 : 0;
	}

	private static boolean lowerDoor(BlockPlaceContext context, BlockPos position) {
		var state = loadedState(context, position);
		return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
	}

	private static BlockState loadedState(BlockPlaceContext context, BlockPos position) {
		var level = context.getLevel();
		return level.isLoaded(position) ? level.getBlockState(position) : Blocks.AIR.defaultBlockState();
	}

	@Override
	protected boolean canPlace(BlockPlaceContext context, BlockState state) {
		return super.canPlace(context, state) && clearGroup(context, positions(context, state), states(state));
	}

	@Override
	protected boolean placeBlock(BlockPlaceContext context, BlockState placementState) {
		var level = context.getLevel();
		if (!(level instanceof ServerLevel server)) {
			return super.placeBlock(context, placementState);
		}
		var ledger = FacilitySavedData.get(server.getServer());
		var positions = positions(context, placementState);
		var states = states(placementState);
		if (!clearGroup(context, positions, states)
				|| !allClear(positions, position -> !ledger.hasGateCleanup(GlobalPos.of(level.dimension(), position)))) {
			return false;
		}
		var previous = positions.stream().map(level::getBlockState).toList();
		if (!writeGroup(positions, states, level::getBlockState,
				(position, state) -> level.setBlock(position, state, TRANSACTION_FLAGS))) {
			return false;
		}
		for (int index = 0; index < positions.size(); index++) {
			var position = positions.get(index);
			var current = states.get(index);
			level.sendBlockUpdated(position, previous.get(index), current, Block.UPDATE_CLIENTS);
			level.updateNeighborsAt(position, current.getBlock());
		}
		return true;
	}

	private static List<BlockState> states(BlockState anchor) {
		var states = new ArrayList<BlockState>(6);
		var facing = anchor.getValue(ContainmentGateBlock.FACING);
		states.add(anchor);
		for (int index = 1; index < 6; index++) {
			states.add(ContainmentGateBlock.partState(facing, index)
					.setValue(ContainmentGatePartBlock.OPEN, anchor.getValue(ContainmentGateBlock.OPEN)));
		}
		return states;
	}

	private static List<BlockPos> positions(BlockPlaceContext context, BlockState state) {
		var result = new ArrayList<BlockPos>(6);
		var facing = state.getValue(ContainmentGateBlock.FACING);
		for (int index = 0; index < 6; index++) {
			result.add(ContainmentGateBlock.cell(context.getClickedPos(), facing, index));
		}
		return result;
	}

	private static boolean clearGroup(BlockPlaceContext context, List<BlockPos> positions, List<BlockState> states) {
		var level = context.getLevel();
		var collision = CollisionContext.placementContext(context.getPlayer());
		for (int index = 0; index < positions.size(); index++) {
			var position = positions.get(index);
			var state = states.get(index);
			if (!level.isLoaded(position) || level.isOutsideBuildHeight(position)
					|| !level.getWorldBorder().isWithinBounds(position) || !level.getBlockState(position).canBeReplaced(context)
					|| !level.isUnobstructed(state, position, collision)
					|| index > 0 && !state.getValue(ContainmentGatePartBlock.OPEN)
					&& !level.isUnobstructed(null, Shapes.block().move(position))) {
				return false;
			}
		}
		return true;
	}

	public static boolean allClear(List<BlockPos> positions, Predicate<BlockPos> clear) {
		return positions.stream().allMatch(clear);
	}

	public static boolean writeGroup(List<BlockPos> positions, List<BlockState> states, Function<BlockPos, BlockState> read,
	                                 BiFunction<BlockPos, BlockState, Boolean> write) {
		var previous = positions.stream().map(read).toList();
		for (int index = 0; index < positions.size(); index++) {
			if (!write.apply(positions.get(index), states.get(index))) {
				for (int rollback = index; rollback >= 0; rollback--) {
					var position = positions.get(rollback);
					var state = previous.get(rollback);
					if (read.apply(position) != state) {
						write.apply(position, state);
					}
				}
				return false;
			}
		}
		return true;
	}
}
