package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.block.LcBlockEntities;

import java.util.HashSet;
import java.util.List;

public final class CustomDoorNodeBlockEntity extends BlockEntity {
	private static final int MAX_FRAME_CELLS = 6;
	private static final int MAX_DISTANCE_SQUARED = 9;
	private List<BlockPos> frame = List.of();

	public CustomDoorNodeBlockEntity(BlockPos pos, BlockState state) {
		super(LcBlockEntities.CUSTOM_DOOR_NODE.get(), pos, state);
	}

	public List<BlockPos> frame() {
		return frame;
	}

	public boolean bindFrame(ServerLevel level, List<BlockPos> positions) {
		if (!validFrame(getBlockPos(), positions)) {
			ContainmentRoomIndex.blockUpdated(level, getBlockPos());
			return false;
		}
		frame = positions.stream().map(BlockPos::immutable).toList();
		setChanged();
		ContainmentRoomIndex.blockUpdated(level, getBlockPos());
		return true;
	}

	static boolean validFrame(BlockPos node, List<BlockPos> positions) {
		return !positions.isEmpty() && positions.size() <= MAX_FRAME_CELLS
				&& new HashSet<>(positions).size() == positions.size()
				&& positions.stream().allMatch(pos -> !pos.equals(node) && pos.distSqr(node) <= MAX_DISTANCE_SQUARED);
	}

	public boolean sealed(BlockGetter level) {
		return validFrame(getBlockPos(), frame) && frame.stream().allMatch(position ->
				(!(level instanceof ServerLevel server) || server.isLoaded(position)) && seals(level, position));
	}

	private static boolean seals(BlockGetter level, BlockPos position) {
		var state = level.getBlockState(position);
		return state.getBlock() instanceof DoorBlock
				? !state.getValue(DoorBlock.OPEN) && !(state.getBlock() instanceof CustomDoorNodeBlock)
				: state.isCollisionShapeFullBlock(level, position);
	}

	public DangerLevel rating(BlockGetter level) {
		if (!sealed(level)) {
			return DangerLevel.ZAYIN;
		}
		int rank = DangerLevel.ALEPH.getLevelValue();
		for (var position : frame) {
			var state = level.getBlockState(position);
			float hardness = state.getDestroySpeed(level, position);
			rank = Math.min(rank, materialRank(hardness, state.getBlock().getExplosionResistance()));
		}
		for (var rating : DangerLevel.values()) {
			if (rating.getLevelValue() == rank) {
				return rating;
			}
		}
		return DangerLevel.ZAYIN;
	}

	static int materialRank(float hardness, float resistance) {
		double physical = hardness < 0 ? DangerLevel.ALEPH.getLevelValue() : hardness;
		return Math.clamp((int) Math.min(physical, resistance / 2), DangerLevel.ZAYIN.getLevelValue(), DangerLevel.ALEPH.getLevelValue());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("door_frame", BlockPos.CODEC.listOf(), frame);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		var saved = input.read("door_frame", BlockPos.CODEC.listOf()).orElse(List.of());
		frame = validFrame(getBlockPos(), saved) ? List.copyOf(saved) : List.of();
	}
}
