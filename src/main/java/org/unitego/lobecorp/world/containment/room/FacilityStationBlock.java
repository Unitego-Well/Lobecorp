package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.unitego.lobecorp.network.containment.ContainmentSync;

public class FacilityStationBlock extends BaseEntityBlock {
	private final FacilityStations.Kind kind;
	private final MapCodec<FacilityStationBlock> codec;

	public FacilityStationBlock(Properties properties, FacilityStations.Kind kind) {
		super(properties);
		this.kind = kind;
		codec = simpleCodec(nextProperties -> new FacilityStationBlock(nextProperties, kind));
	}

	public FacilityStations.Kind kind() {
		return kind;
	}

	@Override
	protected MapCodec<FacilityStationBlock> codec() {
		return codec;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
		return new FacilityStationBlockEntity(position, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
		if (!level.isClientSide() && placer instanceof Player player
				&& level.getBlockEntity(position) instanceof FacilityStationBlockEntity station) {
			station.setOwner(player.getUUID());
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
	                                            BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			ContainmentSync.open(serverPlayer, position);
		}
		return InteractionResult.SUCCESS;
	}
}
