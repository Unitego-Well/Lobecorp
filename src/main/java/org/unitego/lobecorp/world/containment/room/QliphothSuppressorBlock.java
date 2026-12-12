package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

public final class QliphothSuppressorBlock extends Block {
	public static final long COOLDOWN_TICKS = 200;

	public QliphothSuppressorBlock(Properties properties) {
		super(properties);
	}

	public static boolean enabled(ServerLevel level, BlockPos position) {
		return level.isLoaded(position) && level.getBlockState(position).getBlock() instanceof QliphothSuppressorBlock
				&& level.hasNeighborSignal(position);
	}
}
