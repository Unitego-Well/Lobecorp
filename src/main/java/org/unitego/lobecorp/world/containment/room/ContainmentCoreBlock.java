package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.unitego.lobecorp.registry.world.block.LcBlockEntities;
import org.unitego.lobecorp.events.ContainmentEvents;

public class ContainmentCoreBlock extends BaseEntityBlock {
	public static final MapCodec<ContainmentCoreBlock> CODEC = simpleCodec(ContainmentCoreBlock::new);

	public ContainmentCoreBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<ContainmentCoreBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
		return new ContainmentCoreBlockEntity(position, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
		if (level instanceof ServerLevel server && placer instanceof Player player
				&& level.getBlockEntity(position) instanceof ContainmentCoreBlockEntity core) {
			core.assignSupervisor(server, player.getUUID());
			core.refreshRoom(server);
		}
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, LcBlockEntities.CONTAINMENT_CORE.get(), ContainmentCoreBlockEntity::tick);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos position, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, position, movedByPiston);
		if (!state.is(level.getBlockState(position).getBlock())) {
			ContainmentEvents.coreRemoved(level, GlobalPos.of(level.dimension(), position));
		}
	}
}
