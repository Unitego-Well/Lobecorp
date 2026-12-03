package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData.GateCleanup;

import java.util.Set;

public final class ContainmentGatePartBlock extends Block implements IContainmentDoorBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final IntegerProperty INDEX = IntegerProperty.create("part", 1, 5);
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	public ContainmentGatePartBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(INDEX, 1).setValue(OPEN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, INDEX, OPEN);
	}

	@Override
	public BlockPos resolveControllerPos(BlockGetter level, BlockPos position, BlockState state) {
		int index = state.getValue(INDEX);
		return position.relative(state.getValue(FACING).getCounterClockWise(), index / 3).below(index % 3);
	}

	private boolean ownsController(BlockState state, BlockState controller) {
		return controller.getBlock() instanceof ContainmentGateBlock && controller.getValue(ContainmentGateBlock.LARGE)
				&& controller.getValue(ContainmentGateBlock.FACING) == state.getValue(FACING);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player, BlockHitResult hit) {
		var anchor = resolveControllerPos(level, position, state);
		var controller = level.getBlockState(anchor);
		return ownsController(state, controller)
				? ((ContainmentGateBlock) controller.getBlock()).useWithoutItem(controller, level, anchor, player, hit)
				: InteractionResult.PASS;
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos position, BlockState state, Player player) {
		if (player.isCreative() && level instanceof ServerLevel server) {
			destroyController(state, server, position, false);
		}
		return super.playerWillDestroy(level, position, state, player);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos position, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, position, movedByPiston);
		destroyController(state, level, position, true);
	}

	private void destroyController(BlockState state, ServerLevel level, BlockPos position, boolean drops) {
		var anchor = resolveControllerPos(level, position, state);
		if (!level.isLoaded(anchor)) {
			var ledger = FacilitySavedData.get(level.getServer());
			var key = GlobalPos.of(level.dimension(), anchor);
			ledger.queueGateCleanup(new GateCleanup(key, anchor, state.getValue(FACING), 0, drops, ledger.doorUnit(key)));
		} else if (ownsController(state, level.getBlockState(anchor))) {
			level.destroyBlock(anchor, drops);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos position, Block source, Orientation orientation,
	                               boolean movedByPiston) {
		if (level instanceof ServerLevel server) {
			var anchor = resolveControllerPos(server, position, state);
			ContainmentRoomIndex.blockUpdated(server, anchor);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos position, CollisionContext context) {
		return isOpen(world, position, state) ? Block.box(0, 0, 0, 16, 1, 16) : Shapes.block();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos position, CollisionContext context) {
		return isOpen(world, position, state) ? Shapes.empty() : Shapes.block();
	}

	@Override
	public boolean formsClosedBoundary(BlockState state) { return !isOpen(state); }
	@Override
	public Direction outsideFacing(BlockState state) { return state.getValue(FACING).getOpposite(); }
	@Override
	public DangerLevel securityRating(BlockState state) { return DangerLevel.TETH; }
	@Override
	public boolean isOpen(BlockState state) { return state.getValue(OPEN); }
	@Override
	public boolean isLocked(BlockState state) { return false; }

	@Override
	public boolean isOpen(BlockGetter level, BlockPos position, BlockState state) {
		var controller = level.getBlockState(resolveControllerPos(level, position, state));
		return !ownsController(state, controller) || controller.getValue(ContainmentGateBlock.OPEN);
	}

	@Override
	public DangerLevel securityRating(BlockGetter level, BlockPos position, BlockState state) {
		var anchor = resolveControllerPos(level, position, state);
		var controller = level.getBlockState(anchor);
		return ownsController(state, controller)
				? ((ContainmentGateBlock) controller.getBlock()).securityRating(level, anchor, controller)
				: DangerLevel.TETH;
	}

	@Override
	public AABB occupancyBounds(BlockGetter level, BlockPos position, BlockState state) {
		var anchor = resolveControllerPos(level, position, state);
		return new AABB(anchor).minmax(new AABB(ContainmentGateBlock.cell(anchor, state.getValue(FACING), 5)));
	}

	@Override
	public Set<BlockPos> sampledParts(BlockGetter level, BlockPos position, BlockState state) {
		var anchor = resolveControllerPos(level, position, state);
		var controller = level.getBlockState(anchor);
		return ownsController(state, controller)
				? ((ContainmentGateBlock) controller.getBlock()).sampledParts(level, anchor, controller)
				: Set.of(position, anchor);
	}

	@Override
	public boolean tryEmployeePass(ServerLevel level, BlockPos position, BlockState state, FacilityEmployee employee) {
		var anchor = resolveControllerPos(level, position, state);
		var controller = level.getBlockState(anchor);
		return ownsController(state, controller)
				&& ((ContainmentGateBlock) controller.getBlock()).tryEmployeePass(level, anchor, controller, employee);
	}
}
