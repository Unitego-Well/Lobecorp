package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.AABB;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.work.WorkSessions;

import java.util.Locale;

public class AirtightDoorBlock extends DoorBlock implements IContainmentDoorBlock {
	public static final MapCodec<AirtightDoorBlock> CODEC = simpleCodec(AirtightDoorBlock::new);
	public static final BooleanProperty LOCKED = BooleanProperty.create("locked");
	public static final EnumProperty<Lamp> LAMP = EnumProperty.create("lamp", Lamp.class);
	private static final int PASSAGE_TICKS = 20;
	private final DangerLevel rating;
	private final MapCodec<AirtightDoorBlock> ratedCodec;

	public AirtightDoorBlock(Properties properties) {
		this(properties, DangerLevel.TETH);
	}

	public AirtightDoorBlock(Properties properties, DangerLevel rating) {
		super(BlockSetType.OAK, properties);
		this.rating = rating;
		ratedCodec = rating == DangerLevel.TETH ? CODEC : simpleCodec(next -> new AirtightDoorBlock(next, rating));
		registerDefaultState(defaultBlockState().setValue(LOCKED, false).setValue(LAMP, Lamp.STANDBY));
	}

	@Override
	public MapCodec<AirtightDoorBlock> codec() {
		return ratedCodec;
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
		return rating;
	}

	public int maxDurability() {
		return switch (rating) {
			case ZAYIN, TETH -> 100;
			case HE -> 150;
			case WAW -> 250;
			case ALEPH -> 500;
		};
	}

	@Override
	public boolean isLocked(BlockState state) {
		return state.getValue(LOCKED);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
	                                           BlockHitResult hit) {
		if (isOpen(state)) {
			return super.useWithoutItem(state, level, position, player, hit);
		}
		if (!isOpen(state) && level instanceof ServerLevel server && !canOpenAirlock(server, position, state)) {
			if (player instanceof ServerPlayer worker) {
				worker.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.AIRLOCK_BLOCKED), true);
			}
			return InteractionResult.FAIL;
		}
		if (!isLocked(state)) {
			return super.useWithoutItem(state, level, position, player, hit);
		}
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer worker)) {
			return InteractionResult.SUCCESS;
		}
		if (!canUseLockedDoor(server, worker, position, state)) {
			return InteractionResult.FAIL;
		}

		var lower = lowerPosition(position, state);
		super.setOpen(worker, server, state, position, true);
		server.scheduleTick(lower, this, PASSAGE_TICKS);
		return InteractionResult.SUCCESS;
	}

	private boolean canUseLockedDoor(ServerLevel level, ServerPlayer worker, BlockPos position, BlockState state) {
		if (!worker.isAlive() || worker.isSpectator()) {
			return false;
		}
		var ledger = FacilitySavedData.get(level.getServer());
		var lower = lowerPosition(position, state);
		var unitId = ledger.doorUnit(GlobalPos.of(level.dimension(), lower)).orElse(null);
		if (unitId == null) {
			return true;
		}
		var core = FacilityStations.loadedCore(level, ledger, unitId);
		if (core != null && core.containsInterior(level, worker.blockPosition())) {
			return true;
		}
		var relative = worker.position().subtract(lower.getCenter());
		var outside = outsideFacing(state);
		boolean interiorSide = relative.x * outside.getStepX() + relative.z * outside.getStepZ() <= 0;
		return interiorSide || state.getValue(LAMP) != Lamp.STANDBY && WorkSessions.canPass(worker, unitId);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
		if (!isLocked(state) || !isOpen(state)) {
			return;
		}
		var bounds = new AABB(position).minmax(new AABB(position.above()));
		if (!level.getEntitiesOfClass(Player.class, bounds, player -> player.isAlive() && !player.isSpectator()).isEmpty()) {
			level.scheduleTick(position, this, PASSAGE_TICKS);
			return;
		}
		super.setOpen(null, level, state, position, false);
	}

	@Override
	public void setOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {
		if (!open || !isLocked(state) && (!(level instanceof ServerLevel server) || canOpenAirlock(server, position, state))) {
			super.setOpen(entity, level, state, position, open);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos position, Block source,
	                               Orientation orientation, boolean movedByPiston) {
		if (!isLocked(state) && (isOpen(state) || !(level instanceof ServerLevel server)
				|| canOpenAirlock(server, position, state))) {
			super.neighborChanged(state, level, position, source, orientation, movedByPiston);
		}
	}

	private boolean canOpenAirlock(ServerLevel level, BlockPos position, BlockState state) {
		var key = GlobalPos.of(level.dimension(), lowerPosition(position, state));
		return FacilitySavedData.get(level.getServer()).canOpenDoor(key, partner -> {
			if (!partner.dimension().equals(level.dimension()) || !level.isLoaded(partner.pos())) {
				return false;
			}
			var opposite = level.getBlockState(partner.pos());
			return opposite.getBlock() instanceof AirtightDoorBlock door && !door.isOpen(opposite);
		});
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
			if (isOpen(lowerState)) {
				level.scheduleTick(lower, this, PASSAGE_TICKS);
			}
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
