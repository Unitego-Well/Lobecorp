package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.storage.loot.LootParams;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData.GateCleanup;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class ContainmentGateBlock extends AirtightDoorBlock {
	public static final BooleanProperty LARGE = BooleanProperty.create("large");
	private final MapCodec<ContainmentGateBlock> codec;

	public ContainmentGateBlock(Properties properties, DangerLevel rating) {
		super(properties, rating);
		registerDefaultState(defaultBlockState().setValue(LARGE, false));
		codec = simpleCodec(next -> new ContainmentGateBlock(next, rating));
	}

	@Override
	public MapCodec<ContainmentGateBlock> codec() {
		return codec;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LARGE);
	}

	public static BlockPos cell(BlockPos anchor, Direction facing, int index) {
		return anchor.relative(facing.getClockWise(), index / 3).above(index % 3);
	}

	public static BlockState partState(Direction facing, int index) {
		return LcBlocks.CONTAINMENT_GATE_PART.get().defaultBlockState()
				.setValue(ContainmentGatePartBlock.FACING, facing).setValue(ContainmentGatePartBlock.INDEX, index);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
		if (!state.getValue(LARGE)) {
			super.setPlacedBy(level, position, state, placer, stack);
		}
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		var state = super.getStateForPlacement(context);
		if (state == null) {
			return null;
		}
		var level = context.getLevel();
		for (int index = 0; index < 6; index++) {
			var position = cell(context.getClickedPos(), state.getValue(FACING), index);
			if (level.isOutsideBuildHeight(position) || !level.isLoaded(position)
					|| !level.getWorldBorder().isWithinBounds(position) || !level.getBlockState(position).canBeReplaced(context)) {
				return null;
			}
		}
		return state.setValue(LARGE, true).setValue(OPEN, false);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
	                               Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return state.getValue(LARGE) ? state : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
	}

	@Override
	protected void writeOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {
		super.writeOpen(entity, level, state, position, open);
		if (state.getValue(LARGE) && level instanceof ServerLevel server) {
			for (int index = 1; index < 6; index++) {
				var part = cell(position, state.getValue(FACING), index);
				if (server.isLoaded(part)) {
					var current = server.getBlockState(part);
					if (belongs(current, state.getValue(FACING), index)) {
						server.setBlock(part, current.setValue(ContainmentGatePartBlock.OPEN, open), Block.UPDATE_ALL);
					}
				}
			}
		}
	}

	@Override
	protected boolean receivesControlPower(ServerLevel level, BlockPos anchor, BlockState state) {
		return state.getValue(LARGE) ? level.hasNeighborSignal(anchor) : super.receivesControlPower(level, anchor, state);
	}

	@Override
	public void updateAccess(Level level, BlockPos position, BlockState state, boolean locked, Lamp lamp) {
		if (!state.getValue(LARGE)) {
			super.updateAccess(level, position, state, locked, lamp);
		} else {
			var nextState = state.setValue(LOCKED, locked).setValue(LAMP, lamp);
			level.setBlock(position, nextState, Block.UPDATE_CLIENTS);
			closeOnLock(level, position, state, nextState);
		}
	}

	@Override
	public AABB occupancyBounds(BlockGetter level, BlockPos position, BlockState state) {
		return state.getValue(LARGE)
				? new AABB(position).minmax(new AABB(cell(position, state.getValue(FACING), 5)))
				: super.occupancyBounds(level, position, state);
	}

	@Override
	public Set<BlockPos> sampledParts(BlockGetter level, BlockPos position, BlockState state) {
		if (!state.getValue(LARGE)) {
			return Set.of(resolveControllerPos(level, position, state), resolveControllerPos(level, position, state).above());
		}
		var parts = new LinkedHashSet<BlockPos>();
		for (int index = 0; index < 6; index++) {
			parts.add(cell(position, state.getValue(FACING), index));
		}
		return parts;
	}

	public boolean complete(BlockGetter level, BlockPos position, BlockState state) {
		if (!state.getValue(LARGE)) {
			return false;
		}
		var facing = state.getValue(FACING);
		for (int index = 1; index < 6; index++) {
			var part = cell(position, facing, index);
			if (level instanceof ServerLevel server && !server.isLoaded(part) || !belongs(level.getBlockState(part), facing, index)) {
				return false;
			}
		}
		return true;
	}

	@Override
	public DangerLevel securityRating(BlockGetter level, BlockPos position, BlockState state) {
		var configured = super.securityRating(state);
		if (!state.getValue(LARGE)) {
			return configured;
		}
		if (!complete(level, position, state)) {
			return DangerLevel.TETH;
		}
		return configured == DangerLevel.ALEPH && !energized(level, position) ? DangerLevel.WAW : configured;
	}

	public boolean energyField(ServerLevel level, BlockPos position, BlockState state) {
		return super.securityRating(state) == DangerLevel.ALEPH && energized(level, position)
				&& complete(level, position, state) && !isOpen(state);
	}

	private static boolean energized(BlockGetter level, BlockPos position) {
		return level instanceof ServerLevel server && server.hasNeighborSignal(position.above(2));
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? List.of(new ItemStack(this)) : List.of();
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos position, boolean movedByPiston) {
		var ledger = state.getValue(LARGE) ? FacilitySavedData.get(level.getServer()) : null;
		var anchor = GlobalPos.of(level.dimension(), position);
		var unit = ledger == null ? Optional.<UUID>empty() : ledger.doorUnit(anchor);
		super.affectNeighborsAfterRemoval(state, level, position, movedByPiston);
		if (state.getValue(LARGE) && !level.getBlockState(position).is(this)) {
			var facing = state.getValue(FACING);
			for (int index = 1; index < 6; index++) {
				var part = cell(position, facing, index);
				if (!level.isLoaded(part)) {
					ledger.queueGateCleanup(new GateCleanup(anchor, part, facing, index, false, unit));
				} else if (belongs(level.getBlockState(part), facing, index)) {
					level.setBlock(part, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				}
			}
		}
	}

	public static boolean cleanDeferred(ServerLevel level, FacilitySavedData ledger, GateCleanup entry) {
		var position = entry.target().pos();
		if (!level.isLoaded(position)) {
			return false;
		}
		if (!cell(entry.anchor().pos(), entry.facing(), entry.part()).equals(position)) {
			return true;
		}
		var state = level.getBlockState(position);
		if (entry.part() != 0) {
			return !belongs(state, entry.facing(), entry.part())
					|| level.setBlock(position, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}
		if (!(state.getBlock() instanceof ContainmentGateBlock) || !state.getValue(LARGE)
				|| state.getValue(FACING) != entry.facing()
				|| ledger.doorUnit(entry.anchor()).filter(unit -> entry.unit().filter(unit::equals).isEmpty()).isPresent()) {
			return true;
		}
		return level.destroyBlock(position, entry.drop());
	}

	private static boolean belongs(BlockState state, Direction facing, int index) {
		return state.is(LcBlocks.CONTAINMENT_GATE_PART.get()) && state.getValue(ContainmentGatePartBlock.FACING) == facing
				&& state.getValue(ContainmentGatePartBlock.INDEX) == index;
	}
}
