package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.unitego.lobecorp.api.DangerLevel;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CustomDoorNodeBlock extends AirtightDoorBlock implements EntityBlock {
	public static final MapCodec<CustomDoorNodeBlock> CODEC = simpleCodec(CustomDoorNodeBlock::new);
	public static final BooleanProperty NODE = BooleanProperty.create("node");

	public CustomDoorNodeBlock(Properties properties) {
		super(properties, DangerLevel.HE);
		registerDefaultState(defaultBlockState().setValue(NODE, false));
	}

	@Override
	public MapCodec<CustomDoorNodeBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(NODE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(NODE, true).setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
		if (!state.getValue(NODE)) {
			super.setPlacedBy(level, position, state, placer, stack);
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CustomDoorNodeBlockEntity(pos, state);
	}

	public boolean bindAdjacentFrame(ServerLevel level, BlockPos position, BlockState state) {
		var first = position.relative(state.getValue(FACING).getClockWise());
		return level.isLoaded(first) && level.isLoaded(first.above())
				&& level.getBlockEntity(position) instanceof CustomDoorNodeBlockEntity node
				&& node.bindFrame(level, List.of(first, first.above()));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
	                               Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return state.getValue(NODE) ? state : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos position, Block source, Orientation orientation,
	                               boolean movedByPiston) {
		if (!state.getValue(NODE)) {
			super.neighborChanged(state, level, position, source, orientation, movedByPiston);
		} else if (level instanceof ServerLevel server) {
			ContainmentRoomIndex.blockUpdated(server, position);
		}
	}

	@Override
	protected void writeOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {
		super.writeOpen(entity, level, state, position, open);
		if (state.getValue(NODE)) {
			level.updateNeighborsAt(position, this);
			if (level instanceof ServerLevel server) {
				ContainmentRoomIndex.blockUpdated(server, position);
			}
		}
	}

	@Override
	public void updateAccess(Level level, BlockPos position, BlockState state, boolean locked, Lamp lamp) {
		if (!state.getValue(NODE)) {
			super.updateAccess(level, position, state, locked, lamp);
		} else {
			var nextState = state.setValue(LOCKED, locked).setValue(LAMP, lamp);
			level.setBlock(position, nextState, Block.UPDATE_CLIENTS);
			closeOnLock(level, position, state, nextState);
		}
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return state.getValue(NODE);
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(NODE) && isOpen(state) ? 15 : 0;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(NODE) ? (isOpen(state) ? Shapes.empty() : Shapes.block())
				: super.getShape(state, level, pos, context);
	}

	@Override
	public boolean isOpen(BlockGetter level, BlockPos position, BlockState state) {
		return !state.getValue(NODE) ? isOpen(state) : !(level.getBlockEntity(position) instanceof CustomDoorNodeBlockEntity node)
				|| !node.sealed(level);
	}

	@Override
	public boolean formsClosedBoundary(BlockGetter level, BlockPos position, BlockState state) {
		return !isOpen(level, position, state);
	}

	@Override
	public DangerLevel securityRating(BlockGetter level, BlockPos position, BlockState state) {
		return !state.getValue(NODE) ? securityRating(state) : level.getBlockEntity(position) instanceof CustomDoorNodeBlockEntity node
				? node.rating(level) : DangerLevel.ZAYIN;
	}

	@Override
	public Set<BlockPos> sampledParts(BlockGetter level, BlockPos position, BlockState state) {
		var sampled = new HashSet<BlockPos>();
		sampled.add(position);
		if (state.getValue(NODE) && level.getBlockEntity(position) instanceof CustomDoorNodeBlockEntity node) {
			sampled.addAll(node.frame());
		}
		return sampled;
	}

	@Override
	public AABB occupancyBounds(BlockGetter level, BlockPos position, BlockState state) {
		var bounds = super.occupancyBounds(level, position, state);
		for (var cell : sampledParts(level, position, state)) {
			bounds = bounds.minmax(new AABB(cell));
		}
		return bounds;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos position, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, position, movedByPiston);
		ContainmentRoomIndex.blockUpdated(level, position);
	}
}
