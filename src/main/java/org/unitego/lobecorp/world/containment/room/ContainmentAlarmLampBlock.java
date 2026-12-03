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
import net.minecraft.world.phys.BlockHitResult;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;

public class ContainmentAlarmLampBlock extends Block {
	public ContainmentAlarmLampBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.LIT);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
	                                            BlockHitResult hit) {
		if (!level.isClientSide()) {
			level.setBlock(pos, state.cycle(BlockStateProperties.LIT), Block.UPDATE_ALL);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(BlockStateProperties.LIT) ? 15 : 0;
	}

	public static void setLit(ServerLevel level, BlockPos position, BlockState state, boolean lit) {
		if (state.getBlock() instanceof ContainmentAlarmLampBlock && state.getValue(BlockStateProperties.LIT) != lit) {
			level.setBlock(position, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_ALL);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos position, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, position, movedByPiston);
		if (!state.is(level.getBlockState(position).getBlock())) {
			FacilitySavedData.get(level.getServer()).releaseAlarm(GlobalPos.of(level.dimension(), position));
		}
	}
}
