package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.events.ContainmentEvents;

import java.util.Locale;

public class AirtightDoorBlock extends DoorBlock implements IContainmentDoorBlock {
	public static final MapCodec<AirtightDoorBlock> CODEC = simpleCodec(AirtightDoorBlock::new);
	public static final BooleanProperty LOCKED = BooleanProperty.create("locked");
	public static final EnumProperty<Lamp> LAMP = EnumProperty.create("lamp", Lamp.class);

	public AirtightDoorBlock(Properties properties) {
		super(BlockSetType.OAK, properties);
		registerDefaultState(defaultBlockState().setValue(LOCKED, false).setValue(LAMP, Lamp.STANDBY));
	}

	@Override
	public MapCodec<AirtightDoorBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LOCKED, LAMP);
	}

	@Override
	public boolean formsClosedBoundary(BlockState state) {
		return !isOpen(state);
	}

	@Override
	public Direction outsideFacing(BlockState state) {
		return state.getValue(FACING).getOpposite();
	}

	@Override
	public DangerLevel securityRating(BlockState state) {
		return DangerLevel.TETH;
	}

	@Override
	public boolean isLocked(BlockState state) {
		return state.getValue(LOCKED);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
	                                           BlockHitResult hit) {
		return isLocked(state) ? InteractionResult.FAIL : super.useWithoutItem(state, level, position, player, hit);
	}

	@Override
	public void setOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {
		if (!isLocked(state)) {
			super.setOpen(entity, level, state, position, open);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos position, Block source,
	                               Orientation orientation, boolean movedByPiston) {
		if (!isLocked(state)) {
			super.neighborChanged(state, level, position, source, orientation, movedByPiston);
		}
	}

	public BlockPos lowerPosition(BlockPos position, BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? position : position.below();
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos position, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, position, movedByPiston);
		if (!state.is(level.getBlockState(position).getBlock())) {
			ContainmentEvents.doorRemoved(level, GlobalPos.of(level.dimension(), lowerPosition(position, state)));
		}
	}

	public void updateAccess(Level level, BlockPos position, BlockState state, boolean locked, Lamp lamp) {
		var lower = lowerPosition(position, state);
		var lowerState = level.getBlockState(lower);
		var upperState = level.getBlockState(lower.above());
		if (!lowerState.is(this) || !upperState.is(this)) {
			return;
		}

		if (locked && !isLocked(lowerState)) {
			super.setOpen(null, level, lowerState, lower, false);
			lowerState = level.getBlockState(lower);
			upperState = level.getBlockState(lower.above());
		}

		level.setBlock(lower, lowerState.setValue(LOCKED, locked).setValue(LAMP, lamp), Block.UPDATE_CLIENTS);
		level.setBlock(lower.above(), upperState.setValue(LOCKED, locked).setValue(LAMP, lamp), Block.UPDATE_CLIENTS);
	}

	public enum Lamp implements StringRepresentable {
		STANDBY(4),
		WORKING(7),
		ALERT(10);

		private final int lightLevel;

		Lamp(int lightLevel) {
			this.lightLevel = lightLevel;
		}

		public int lightLevel() {
			return lightLevel;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
