package org.unitego.lobecorp.world.containment.room;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData.GateCleanup;
import org.unitego.lobecorp.world.item.block.ContainmentGateBlockItem;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class FacilityGateTest {
	@Test
	void allSixCellsMapToOneDoorAndBoundsIncludeUpperSide() {
		var world = EmptyBlockGetter.INSTANCE;
		var anchor = new BlockPos(5, 8, 12);
		var gate = LcBlocks.HEAVY_BLAST_DOOR.get();
		var part = LcBlocks.CONTAINMENT_GATE_PART.get();
		for (var facing : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)) {
			var state = gate.defaultBlockState().setValue(ContainmentGateBlock.LARGE, true).setValue(ContainmentGateBlock.FACING, facing);
			var bounds = gate.occupancyBounds(world, anchor, state);
			assertEquals(6, gate.sampledParts(world, anchor, state).size());
			for (int index = 1; index < 6; index++) {
				var side = ContainmentGateBlock.cell(anchor, facing, index);
				var partState = part.defaultBlockState().setValue(ContainmentGatePartBlock.FACING, facing)
						.setValue(ContainmentGatePartBlock.INDEX, index);
				assertEquals(anchor, part.resolveControllerPos(world, side, partState));
				assertEquals(bounds, part.occupancyBounds(world, side, partState));
				assertTrue(bounds.intersects(new AABB(side).deflate(.2)));
			}
		}
	}

	@Test
	void breakingSideRequestsOneControllerDropAndCleanupCannotReenter() {
		var level = mock(ServerLevel.class);
		var server = mock(MinecraftServer.class);
		var ledger = new FacilitySavedData();
		var anchor = BlockPos.ZERO;
		var facing = Direction.NORTH;
		var side = ContainmentGateBlock.cell(anchor, facing, 5);
		var gate = LcBlocks.HEAVY_BLAST_DOOR.get();
		var part = LcBlocks.CONTAINMENT_GATE_PART.get();
		var gateState = gate.defaultBlockState().setValue(ContainmentGateBlock.LARGE, true).setValue(ContainmentGateBlock.FACING, facing);
		var world = new HashMap<BlockPos, BlockState>();
		world.put(anchor, gateState);
		for (int index = 1; index < 5; index++) {
			world.put(ContainmentGateBlock.cell(anchor, facing, index), ContainmentGateBlock.partState(facing, index));
		}
		var location = GlobalPos.of(Level.OVERWORLD, anchor);
		var unit = UUID.randomUUID();
		var facility = UUID.randomUUID();
		ledger.createFacility(facility, UUID.randomUUID());
		ledger.registerUnit(unit, facility, location);
		ledger.claimDoor(unit, location);
		when(level.getServer()).thenReturn(server);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.isLoaded(any(BlockPos.class))).thenReturn(true);
		when(level.getBlockState(any(BlockPos.class))).thenAnswer(call -> world.getOrDefault(call.getArgument(0), Blocks.AIR.defaultBlockState()));
		when(level.destroyBlock(anchor, true)).thenAnswer(call -> {
			var removed = world.remove(anchor);
			assertEquals(gateState, removed);
			gate.affectNeighborsAfterRemoval(removed, level, anchor, false);
			return true;
		});
		when(level.setBlock(any(BlockPos.class), any(BlockState.class), anyInt())).thenAnswer(call -> {
			BlockPos position = call.getArgument(0);
			int flags = call.getArgument(2);
			var removed = world.remove(position);
			assertTrue((flags & Block.UPDATE_SUPPRESS_DROPS) != 0);
			part.affectNeighborsAfterRemoval(removed, level, position, false);
			return true;
		});
		try (var service = mockStatic(FacilitySavedData.class, withSettings().mockMaker(MockMakers.INLINE))) {
			service.when(() -> FacilitySavedData.get(server)).thenReturn(ledger);
			part.affectNeighborsAfterRemoval(ContainmentGateBlock.partState(facing, 5), level, side, false);
		}
		verify(level, times(1)).destroyBlock(anchor, true);
		assertTrue(world.isEmpty());
		assertFalse(ledger.ownsDoor(unit, location));
	}

	@Test
	void placementChecksSideCellsAndRestoresTheWholeSnapshotOnWriteFailure() {
		var anchor = BlockPos.ZERO;
		var facing = Direction.NORTH;
		var positions = new ArrayList<BlockPos>();
		var states = new ArrayList<BlockState>();
		var world = new HashMap<BlockPos, BlockState>();
		for (int index = 0; index < 6; index++) {
			var position = ContainmentGateBlock.cell(anchor, facing, index);
			positions.add(position);
			states.add(Blocks.IRON_BLOCK.defaultBlockState());
			world.put(position, index == 2 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
		}
		assertFalse(ContainmentGateBlockItem.allClear(positions, position -> !position.equals(positions.getLast())));
		var previous = Map.copyOf(world);
		assertFalse(ContainmentGateBlockItem.writeGroup(positions, states, world::get, (position, state) -> {
			if (position.equals(positions.get(4)) && state.is(Blocks.IRON_BLOCK)) {
				return false;
			}
			world.put(position, state);
			return true;
		}));
		assertEquals(previous, world);
	}

	@Test
	void deferredCrossChunkPartCleanupSurvivesReloadAndDoesNotDrop() {
		var ledger = new FacilitySavedData();
		var anchor = GlobalPos.of(Level.OVERWORLD, new BlockPos(15, 0, 0));
		var facing = Direction.NORTH;
		var side = ContainmentGateBlock.cell(anchor.pos(), facing, 3);
		assertFalse(ChunkPos.containing(anchor.pos()).equals(ChunkPos.containing(side)));
		var chunk = ChunkPos.containing(side);
		var legacy = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
		assertTrue(legacy.gateCleanup(Level.OVERWORLD, chunk).isEmpty());
		ledger.queueGateCleanup(new GateCleanup(anchor, side, facing, 3, false, Optional.empty()));
		var saved = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		var entry = restored.gateCleanup(Level.OVERWORLD, chunk).getFirst();
		assertEquals(anchor, entry.anchor());
		var world = mock(ServerLevel.class);
		when(world.isLoaded(side)).thenReturn(false, true);
		when(world.getBlockState(side)).thenReturn(ContainmentGateBlock.partState(facing, 3));
		when(world.setBlock(side, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS)).thenReturn(true);
		assertFalse(ContainmentGateBlock.cleanDeferred(world, restored, entry));
		assertTrue(restored.hasGateCleanup(entry.target()));
		assertTrue(ContainmentGateBlock.cleanDeferred(world, restored, entry));
		restored.completeGateCleanup(entry);
		assertFalse(restored.hasGateCleanup(entry.target()));
	}

	@Test
	void minecartInSideCellRejectsItemPlacementWithoutConsumingIt() {
		var fixture = new GatePlacement();
		var side = ContainmentGateBlock.cell(BlockPos.ZERO, Direction.NORTH, 3);
		var minecart = mock(Minecart.class);
		minecart.blocksBuilding = true;
		minecart.setBoundingBox(new AABB(side).deflate(.15));
		when(fixture.level.getEntities(isNull(), any(AABB.class))).thenAnswer(call -> {
			AABB bounds = call.getArgument(1);
			return bounds.intersects(minecart.getBoundingBox()) ? List.of(minecart) : List.of();
		});
		assertEquals(InteractionResult.FAIL, fixture.item.place(fixture.context));
		assertEquals(2, fixture.stack.getCount());
		assertTrue(fixture.world.isEmpty());
	}

	@Test
	void itemFacingAppliesToEveryCellButCannotChangeControllerStructure() {
		var fixture = new GatePlacement();
		var supplied = BlockItemStateProperties.EMPTY.with(ContainmentGateBlock.FACING, Direction.SOUTH)
				.with(ContainmentGateBlock.HALF, DoubleBlockHalf.UPPER).with(ContainmentGateBlock.LARGE, false);
		fixture.stack.set(DataComponents.BLOCK_STATE, supplied);
		try (var savedData = mockStatic(FacilitySavedData.class, withSettings().mockMaker(MockMakers.INLINE))) {
			savedData.when(() -> FacilitySavedData.get(fixture.server)).thenReturn(new FacilitySavedData());
			assertTrue(fixture.item.place(fixture.context).consumesAction());
		}
		assertEquals(1, fixture.stack.getCount());
		assertEquals(supplied, fixture.stack.get(DataComponents.BLOCK_STATE));
		assertEquals(6, fixture.world.size());
		var anchor = fixture.world.get(BlockPos.ZERO);
		assertEquals(Direction.SOUTH, anchor.getValue(ContainmentGateBlock.FACING));
		assertEquals(DoubleBlockHalf.LOWER, anchor.getValue(ContainmentGateBlock.HALF));
		assertTrue(anchor.getValue(ContainmentGateBlock.LARGE));
		for (int index = 1; index < 6; index++) {
			var cell = ContainmentGateBlock.cell(BlockPos.ZERO, Direction.SOUTH, index);
			var part = fixture.world.get(cell);
			assertEquals(Direction.SOUTH, part.getValue(ContainmentGatePartBlock.FACING));
			assertEquals(index, part.getValue(ContainmentGatePartBlock.INDEX));
		}
	}

	@Test
	void rightSideClickWithoutItemComponentsRetainsVanillaRightHinge() {
		var fixture = new GatePlacement();
		when(fixture.context.getClickLocation()).thenReturn(new Vec3(.75, .5, .5));
		try (var savedData = mockStatic(FacilitySavedData.class, withSettings().mockMaker(MockMakers.INLINE))) {
			savedData.when(() -> FacilitySavedData.get(fixture.server)).thenReturn(new FacilitySavedData());
			assertTrue(fixture.item.place(fixture.context).consumesAction());
		}
		assertEquals(6, fixture.world.size());
		assertEquals(DoorHingeSide.RIGHT, fixture.world.get(BlockPos.ZERO).getValue(ContainmentGateBlock.HINGE));
	}

	private static final class GatePlacement {
		private final ServerLevel level = mock(ServerLevel.class);
		private final MinecraftServer server = mock(MinecraftServer.class);
		private final BlockPlaceContext context = mock(BlockPlaceContext.class);
		private final ContainmentGateBlockItem item = LcItems.HEAVY_BLAST_DOOR.get();
		private final ItemStack stack = new ItemStack(Holder.<Item>direct(item), 2);
		private final Map<BlockPos, BlockState> world = new HashMap<>();

		private GatePlacement() {
			when(level.getServer()).thenReturn(server);
			when(level.dimension()).thenReturn(Level.OVERWORLD);
			when(level.enabledFeatures()).thenReturn(FeatureFlags.DEFAULT_FLAGS);
			when(level.isLoaded(any(BlockPos.class))).thenReturn(true);
			when(level.getWorldBorder()).thenReturn(new WorldBorder());
			when(level.getMaxY()).thenReturn(319);
			when(level.getBlockState(any(BlockPos.class))).thenAnswer(call -> {
				BlockPos position = call.getArgument(0);
				return world.getOrDefault(position, position.getY() < 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
			});
			doCallRealMethod().when(level).isUnobstructed(any(BlockState.class), any(BlockPos.class), any(CollisionContext.class));
			doCallRealMethod().when(level).isUnobstructed(isNull(Entity.class), any(VoxelShape.class));
			when(level.setBlock(any(BlockPos.class), any(BlockState.class), anyInt())).thenAnswer(call -> {
				world.put(call.getArgument(0), call.getArgument(1));
				return true;
			});
			when(context.getLevel()).thenReturn(level);
			when(context.getClickedPos()).thenReturn(BlockPos.ZERO);
			when(context.getHorizontalDirection()).thenReturn(Direction.NORTH);
			when(context.getClickLocation()).thenReturn(new Vec3(.5, .5, .5));
			when(context.getItemInHand()).thenReturn(stack);
			when(context.canPlace()).thenReturn(true);
		}
	}

	@Test
	void sameCoordinatesInDifferentDimensionAreBlockedBySideOnlyEnergyGate() {
		var level = mock(ServerLevel.class);
		var core = mock(ContainmentCoreBlockEntity.class);
		var gate = LcBlocks.QLIPHOTH_ENERGY_GATE.get();
		var anchor = BlockPos.ZERO;
		var facing = Direction.NORTH;
		var side = ContainmentGateBlock.cell(anchor, facing, 3);
		var inside = side.north();
		var state = gate.defaultBlockState().setValue(ContainmentGateBlock.LARGE, true).setValue(ContainmentGateBlock.FACING, facing);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.isLoaded(any(BlockPos.class))).thenReturn(true);
		when(level.getBlockState(anchor)).thenReturn(state);
		for (int index = 1; index < 6; index++) {
			when(level.getBlockState(ContainmentGateBlock.cell(anchor, facing, index))).thenReturn(ContainmentGateBlock.partState(facing, index));
		}
		when(level.hasNeighborSignal(anchor.above(2))).thenReturn(true);
		var room = new ContainmentRoomSnapshot(ContainmentRoomStatus.SEALED_STABLE, Optional.empty(), 1, 1,
				Set.of(side), Set.of(inside), Set.of(side, inside), 0);
		when(core.refreshRoom(level)).thenReturn(room);
		doCallRealMethod().when(core).isolates(eq(level), any(BlockPos.class), any(), any(BlockPos.class));
		assertFalse(core.isolates(level, inside, Level.OVERWORLD, inside));
		assertTrue(core.isolates(level, inside, Level.NETHER, inside));
		assertTrue(core.isolates(level, inside, Level.OVERWORLD, side.south()));
	}

	@Test
	void bothNewControllersDeferClosingWhenAnOpenDoorBecomesLocked() {
		var position = BlockPos.ZERO;
		var gate = LcBlocks.HEAVY_BLAST_DOOR.get();
		var node = LcBlocks.CUSTOM_DOOR_NODE.get();
		var states = List.of(gate.defaultBlockState().setValue(ContainmentGateBlock.LARGE, true),
				node.defaultBlockState().setValue(CustomDoorNodeBlock.NODE, true));
		for (var state : states) {
			var door = (AirtightDoorBlock) state.getBlock();
			var level = mock(ServerLevel.class);
			var opened = state.setValue(AirtightDoorBlock.OPEN, true);
			var locked = opened.setValue(AirtightDoorBlock.LOCKED, true).setValue(AirtightDoorBlock.LAMP, AirtightDoorBlock.Lamp.WORKING);
			when(level.getBlockState(position)).thenReturn(locked);
			when(level.getEntitiesOfClass(eq(Player.class), any(AABB.class), any())).thenReturn(List.of(mock(Player.class)));
			door.updateAccess(level, position, opened, true, AirtightDoorBlock.Lamp.WORKING);
			verify(level).setBlock(position, locked, Block.UPDATE_CLIENTS);
			verify(level).scheduleTick(position, door, 20);
		}
	}

	@Test
	void legacyDoorPowerLossSchedulesCloseInsteadOfClippingAnOccupant() {
		var level = mock(ServerLevel.class);
		var door = LcBlocks.AIRTIGHT_DOOR.get();
		var position = BlockPos.ZERO;
		var powered = door.defaultBlockState().setValue(AirtightDoorBlock.OPEN, true).setValue(AirtightDoorBlock.POWERED, true);
		var unpowered = powered.setValue(AirtightDoorBlock.POWERED, false);
		when(level.isLoaded(position)).thenReturn(true);
		when(level.getBlockState(position)).thenReturn(powered, unpowered);
		when(level.getEntitiesOfClass(eq(Player.class), any(AABB.class), any())).thenReturn(List.of(mock(Player.class)));
		door.neighborChanged(powered, level, position, Blocks.STONE, null, false);
		verify(level).setBlock(position, unpowered, Block.UPDATE_CLIENTS);
		verify(level).scheduleTick(position, door, 20);
	}

	@Test
	void oldUpperDoorRetainsLowerAnchorAndNoLargePartsAreAssumed() {
		var gate = LcBlocks.QLIPHOTH_ENERGY_GATE.get();
		var lower = gate.defaultBlockState();
		assertFalse(lower.getValue(ContainmentGateBlock.LARGE));
		var upper = lower.setValue(ContainmentGateBlock.HALF, DoubleBlockHalf.UPPER);
		var anchor = BlockPos.ZERO;
		assertEquals(anchor, gate.resolveControllerPos(EmptyBlockGetter.INSTANCE, anchor.above(), upper));
		assertEquals(2, gate.occupancyBounds(EmptyBlockGetter.INSTANCE, anchor.above(), upper).getYsize());
		assertEquals(2, gate.sampledParts(EmptyBlockGetter.INSTANCE, anchor, lower).size());
		assertEquals(DangerLevel.ALEPH, gate.securityRating(EmptyBlockGetter.INSTANCE, anchor, lower));
	}

	@Test
	void customFrameNeedsActualMaterialAndRejectsOverReach() {
		var node = new CustomDoorNodeBlockEntity(BlockPos.ZERO,
				LcBlocks.CUSTOM_DOOR_NODE.get().defaultBlockState().setValue(CustomDoorNodeBlock.NODE, true));
		var world = mock(ServerLevel.class);
		var lower = new BlockPos(1, 0, 0);
		var upper = lower.above();
		assertFalse(node.bindFrame(world, List.of(new BlockPos(9, 0, 0))));
		assertTrue(node.bindFrame(world, List.of(lower, upper)));
		when(world.isLoaded(lower)).thenReturn(true);
		when(world.isLoaded(upper)).thenReturn(true);
		when(world.getBlockState(lower)).thenReturn(Blocks.OBSIDIAN.defaultBlockState());
		when(world.getBlockState(upper)).thenReturn(Blocks.AIR.defaultBlockState(), Blocks.STONE.defaultBlockState());
		assertFalse(node.sealed(world));
		assertTrue(node.sealed(world));
		assertTrue(CustomDoorNodeBlockEntity.materialRank(50, 1200) > CustomDoorNodeBlockEntity.materialRank(1.5F, 6));
	}

	@Test
	void suppressorCooldownIsCommittedOnceAndSurvivesReload() {
		var species = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace("test_suppressor"));
		var definition = new AbnormalityDefinition(Optional.empty(), DangerLevel.ZAYIN,
				new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 4, 2, Map.of(), List.of(), false);
		var ledger = new FacilitySavedDataDefinition(definition);
		var facility = UUID.randomUUID();
		var unit = UUID.randomUUID();
		var specimen = UUID.randomUUID();
		var position = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
		ledger.createFacility(facility, UUID.randomUUID());
		ledger.registerUnit(unit, facility, position);
		assertEquals(0, ledger.suppressorCooldown(unit));
		ledger.beginShift(facility, 10, 0, 20);
		ledger.addSpecimen(facility, specimen, new SpecimenData(species, SpecimenState.CONTAINED,
				2, 1, Optional.of(position), Optional.empty(), Optional.empty(), 0, 0, 0, 0).withUnitId(unit));
		long version = ledger.specimen(facility, specimen).orElseThrow().claimVersion();
		assertTrue(ledger.trySettleWork(facility, unit, specimen, version, 0, -1, 10, true));
		assertFalse(ledger.trySettleWork(facility, unit, specimen, version, 0, -1, 20, true));
		assertEquals(2, ledger.specimen(facility, specimen).orElseThrow().qliphoth());
		var saved = FacilitySavedData.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow();
		var restored = FacilitySavedData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertEquals(10 + QliphothSuppressorBlock.COOLDOWN_TICKS, restored.suppressorCooldown(unit));
	}

	private static final class FacilitySavedDataDefinition extends FacilitySavedData {
		private FacilitySavedDataDefinition(AbnormalityDefinition definition) {
			super(ignored -> definition);
		}
	}
}
