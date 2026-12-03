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
import net.minecraft.world.level.BlockGetter;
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
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;

import java.util.Locale;

public class AirtightDoorBlock extends DoorBlock implements IContainmentDoorBlock {
	public static final MapCodec<AirtightDoorBlock> CODEC = simpleCodec(AirtightDoorBlock::new);
	public static final BooleanProperty LOCKED = BooleanProperty.create("locked");
	public static final BooleanProperty PASSAGE_CLOSE_PENDING = BooleanProperty.create("passage_close_pending");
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
		registerDefaultState(defaultBlockState().setValue(LOCKED, false).setValue(LAMP, Lamp.STANDBY)
				.setValue(PASSAGE_CLOSE_PENDING, false));
	}

	@Override
	public MapCodec<? extends AirtightDoorBlock> codec() {
		return ratedCodec;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LOCKED, LAMP, PASSAGE_CLOSE_PENDING);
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
	public Lamp lamp(BlockState state) {
		return state.getValue(LAMP);
	}

	@Override
	public BlockPos resolveControllerPos(BlockGetter level, BlockPos position, BlockState state) {
		return lowerPosition(position, state);
	}

	@Override
	public AABB occupancyBounds(BlockGetter level, BlockPos position, BlockState state) {
		var lower = resolveControllerPos(level, position, state);
		return new AABB(lower).minmax(new AABB(lower.above()));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
	                                           BlockHitResult hit) {
		if (isOpen(state)) {
			if (level instanceof ServerLevel server && occupied(server, occupancyBounds(server, position, state))) {
				return InteractionResult.FAIL;
			}
			writeOpen(player, level, state, position, false);
			return InteractionResult.SUCCESS;
		}
		if (!isOpen(state) && level instanceof ServerLevel server && !canOpenAirlock(server, position, state)) {
			if (player instanceof ServerPlayer worker) {
				worker.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.AIRLOCK_BLOCKED), true);
			}
			return InteractionResult.FAIL;
		}
		if (!isLocked(state)) {
			writeOpen(player, level, state, position, true);
			return InteractionResult.SUCCESS;
		}
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer worker)) {
			return InteractionResult.SUCCESS;
		}
		if (!canUseLockedDoor(server, worker, position, state)) {
			return InteractionResult.FAIL;
		}

		var lower = lowerPosition(position, state);
		writeOpen(worker, server, state, position, true);
		schedulePassageClose(server, lower);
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
		if (!isOpen(state) || !isLocked(state) && state.getValue(POWERED) && !state.getValue(PASSAGE_CLOSE_PENDING)) {
			return;
		}
		requestClose(null, level, state, position, false);
	}

	public boolean tryEmployeePass(ServerLevel level, BlockPos position, BlockState state, FacilityEmployee employee) {
		var lower = lowerPosition(position, state);
		var ledger = FacilitySavedData.get(level.getServer());
		var unit = ledger.doorUnit(GlobalPos.of(level.dimension(), lower)).orElse(null);
		if (!employee.isAlive() || employee.distanceToSqr(lower.getCenter()) > 5
				|| !(unit == null ? employee.exiting() && employee.mayUseDoor(lower) : employee.mayUseDoor(unit, lower))
				|| !canOpenAirlock(level, position, state)) {
			return false;
		}
		var partner = employee.pairedDoor(lower);
		if (partner != null && !partnerClosed(level, GlobalPos.of(level.dimension(), partner), employee.exiting())) {
			return false;
		}
		if (!isOpen(state)) {
			writeOpen(employee, level, state, position, true);
			schedulePassageClose(level, lower);
		}
		return true;
	}

	public void finishEmployeePass(ServerLevel level, BlockPos position, BlockState state) {
		requestClose(null, level, state, position, true);
	}

	protected static boolean occupied(ServerLevel level, AABB bounds) {
		return !level.getEntitiesOfClass(Player.class, bounds, player -> player.isAlive() && !player.isSpectator()).isEmpty()
				|| !level.getEntitiesOfClass(FacilityEmployee.class, bounds, FacilityEmployee::isAlive).isEmpty();
	}

	@Override
	public void setOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {
		if (!open && level instanceof ServerLevel server) {
			requestClose(entity, server, state, position, true);
		} else if (!open || !isLocked(state) && (!(level instanceof ServerLevel server) || canOpenAirlock(server, position, state))) {
			writeOpen(entity, level, state, position, open);
		}
	}

	private void schedulePassageClose(ServerLevel level, BlockPos anchor) {
		var primary = level.getBlockState(anchor);
		if (primary.is(this) && isOpen(primary)) {
			level.setBlock(anchor, primary.setValue(PASSAGE_CLOSE_PENDING, true), Block.UPDATE_CLIENTS);
			level.scheduleTick(anchor, this, PASSAGE_TICKS);
		}
	}

	private void requestClose(Entity entity, ServerLevel level, BlockState state, BlockPos position, boolean passage) {
		var anchor = resolveControllerPos(level, position, state);
		var primary = level.getBlockState(anchor);
		if (!primary.is(this) || !isOpen(primary)) {
			return;
		}
		if (occupied(level, occupancyBounds(level, anchor, primary))) {
			if (passage) {
				schedulePassageClose(level, anchor);
			} else {
				level.scheduleTick(anchor, this, PASSAGE_TICKS);
			}
		} else {
			writeOpen(entity, level, primary, anchor, false);
		}
	}

	protected void writeOpen(Entity entity, Level level, BlockState state, BlockPos position, boolean open) {
		super.setOpen(entity, level, open ? state : state.setValue(PASSAGE_CLOSE_PENDING, false), position, open);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos position, Block source,
	                               Orientation orientation, boolean movedByPiston) {
		if (!(level instanceof ServerLevel server) || source == this || isLocked(state)) {
			return;
		}
		var anchor = resolveControllerPos(level, position, state);
		if (!level.isLoaded(anchor)) {
			return;
		}
		var primary = level.getBlockState(anchor);
		if (!primary.is(this)) {
			return;
		}
		boolean powered = receivesControlPower(server, anchor, primary);
		if (primary.getValue(POWERED) != powered && (!powered || isOpen(primary) || canOpenAirlock(server, anchor, primary))) {
			primary = primary.setValue(POWERED, powered);
			server.setBlock(anchor, primary, Block.UPDATE_CLIENTS);
			if (powered) {
				if (!isOpen(primary)) {
					writeOpen(null, server, primary, anchor, true);
				}
			} else {
				requestClose(null, server, primary, anchor, false);
			}
		}
	}

	protected boolean receivesControlPower(ServerLevel level, BlockPos anchor, BlockState state) {
		return level.hasNeighborSignal(anchor) || level.hasNeighborSignal(anchor.above());
	}

	protected final void closeOnLock(Level level, BlockPos position, BlockState oldState, BlockState nextState) {
		if (nextState.getValue(LOCKED) && !oldState.getValue(LOCKED) && level instanceof ServerLevel server) {
			requestClose(null, server, nextState, position, false);
		}
	}

	protected boolean canOpenAirlock(ServerLevel level, BlockPos position, BlockState state) {
		var lower = lowerPosition(position, state);
		var key = GlobalPos.of(level.dimension(), lower);
		var ledger = FacilitySavedData.get(level.getServer());
		if (!ledger.canOpenDoor(key, partner -> partnerClosed(level, partner, false))) {
			return false;
		}
		if (ledger.airlockPartner(key).isPresent()) {
			return true;
		}
		for (var employee : level.getEntitiesOfClass(FacilityEmployee.class, new AABB(lower).inflate(40),
				worker -> worker.isAlive() && worker.exiting())) {
			var partner = employee.pairedDoor(lower);
			if (partner != null && !partnerClosed(level, GlobalPos.of(level.dimension(), partner), true)) {
				return false;
			}
		}
		return true;
	}

	private static boolean partnerClosed(ServerLevel level, GlobalPos partner, boolean removedDoorAllowed) {
		if (!partner.dimension().equals(level.dimension()) || !level.isLoaded(partner.pos())) {
			return false;
		}
		var opposite = level.getBlockState(partner.pos());
		return opposite.getBlock() instanceof IContainmentDoorBlock door
				? !door.isOpen(opposite) && !door.isOpen(level, partner.pos(), opposite) : removedDoorAllowed;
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

		var nextState = lowerState.setValue(LOCKED, locked).setValue(LAMP, lamp);
		level.setBlock(lower, nextState, Block.UPDATE_CLIENTS);
		level.setBlock(lower.above(), upperState.setValue(LOCKED, locked).setValue(LAMP, lamp), Block.UPDATE_CLIENTS);
		closeOnLock(level, lower, lowerState, nextState);
	}

	@Override
	public void updateAccess(ServerLevel level, BlockPos position, BlockState state, boolean locked, Lamp lamp) {
		updateAccess((Level) level, position, state, locked, lamp);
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
