package org.unitego.lobecorp.integration;

import com.google.common.util.concurrent.Uninterruptibles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.room.ContainmentGateBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentSight;
import org.unitego.lobecorp.world.containment.room.FacilityStationBlockEntity;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.containment.room.ObservationWindowBlock;
import org.unitego.lobecorp.world.containment.room.QliphothSuppressorBlock;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;
import org.unitego.lobecorp.world.entity.damage.SoulType;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.item.component.DormantEggData;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessRuntimeIntegrationTest {
	private static HeadlessTestServer server;

	@BeforeAll
	static void start(@TempDir Path world) throws Exception {
		server = HeadlessTestServer.start(world);
	}

	@AfterAll
	static void stop() {
		if (server != null) {
			server.close();
		}
	}

	@Test
	@Timeout(15)
	void interruptedDatapackLoadingReleasesWorldLock(@TempDir Path world) throws Exception {
		var backgroundStarted = new CountDownLatch(1);
		var backgroundInterrupted = new CountDownLatch(1);
		var releaseBackground = new CountDownLatch(1);
		var interrupted = new CompletableFuture<Boolean>();
		var worker = Thread.startVirtualThread(() -> {
			try (var ignored = HeadlessTestServer.start(world, () -> {
				backgroundStarted.countDown();
				while (!Thread.currentThread().isInterrupted()) {
					LockSupport.park();
				}
				backgroundInterrupted.countDown();
				Uninterruptibles.awaitUninterruptibly(releaseBackground);
			})) {
				interrupted.completeExceptionally(new AssertionError("Interrupted loading unexpectedly started the server"));
			} catch (InterruptedException expected) {
				interrupted.complete(Thread.currentThread().isInterrupted());
			} catch (Exception | Error failure) {
				interrupted.completeExceptionally(failure);
			}
		});
		try {
			assertTrue(backgroundStarted.await(5, TimeUnit.SECONDS));
			worker.interrupt();
			assertTrue(backgroundInterrupted.await(5, TimeUnit.SECONDS));
			assertThrows(TimeoutException.class, () -> interrupted.get(100, TimeUnit.MILLISECONDS));
		} finally {
			releaseBackground.countDown();
			if (backgroundInterrupted.getCount() != 0) {
				worker.interrupt();
			}
		}
		assertTrue(interrupted.get(5, TimeUnit.SECONDS));
		worker.join(1000);
		assertFalse(worker.isAlive());
		LevelStorageSource.createDefault(world).validateAndCreateAccess("test-world").close();
	}

	@Test
	void datapacksLoadRecipeAndDamageTags() {
		var level = server.overworld();
		var input = CraftingInput.of(2, 2, List.of(new ItemStack(LcItems.ECHO_SHARD.get()), new ItemStack(Items.PAPER),
				ItemStack.EMPTY, new ItemStack(LcItems.ECHO_SHARD.get())));
		var recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
		assertEquals(LcItems.ANOMALY_TRACE_CARRIER.getId(), recipe.id().identifier());
		var product = recipe.value().assemble(input);
		assertTrue(product.is(LcItems.ANOMALY_TRACE_CARRIER.get()));
		assertEquals(1, product.getCount());

		var damageTypes = server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE);
		for (var color : LcDamageType.values()) {
			assertTrue(damageTypes.getOrThrow(LcDamageTypes.SKILL.key(color)).is(color.getTag()), color.name());
		}
		var compensation = damageTypes.getOrThrow(LcDamageTypes.SOUL_COMPENSATION);
		assertTrue(compensation.is(DamageTypeTags.BYPASSES_SHIELD));
		assertFalse(compensation.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
	}

	@Test
	void catalogSpawnsIndependentStandInsInTheWorld() {
		assertEquals(85, LcAbnormalities.definitionKeys().size());
		assertEquals("training_rabbits", LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.TRAINING_RABBITS.get())
				.orElseThrow().identifier().getPath());
		assertEquals("the_queen_of_hatred", LcAbnormalities.findByEntityType(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get())
				.orElseThrow().identifier().getPath());
		var level = server.overworld();
		var protectedSpecimen = standIn("one_sin_and_hundreds_of_good_deeds", 0);
		var escapableSpecimen = standIn("the_knight_of_despair", 3);
		try {
			var protectedHealth = protectedSpecimen.getHealth();
			var escapableHealth = escapableSpecimen.getHealth();
			assertFalse(protectedSpecimen.hurtServer(level, level.damageSources().generic(), 2));
			assertEquals(protectedHealth, protectedSpecimen.getHealth());
			assertTrue(escapableSpecimen.hurtServer(level, level.damageSources().generic(), 2));
			assertTrue(escapableSpecimen.getHealth() < escapableHealth);
			assertTrue(LcAbnormalities.findByEntityType(protectedSpecimen.getType()).isEmpty());
		} finally {
			protectedSpecimen.discard();
			escapableSpecimen.discard();
		}
	}

	@Test
	void fourColorDamageSettlesSoulCompensationAfterTheParentPost() {
		var level = server.overworld();
		var target = EntityType.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		target.setPos(5.5, -59, 0.5);
		assertTrue(level.addFreshEntity(target));
		try {
			ResourceBreakUtil.setSoulType(target, Holder.direct(new SoulType(0, -1)));
			target.getAttribute(LcAttributes.MAX_THE_SOUL).setBaseValue(20);
			target.getAttribute(LcAttributes.THE_SOUL_VULNERABLE).setBaseValue(1);
			LcDamageUtil.setTheSoul(target, 1);
			var events = new ArrayList<LivingDamageEvent.Post>();
			Consumer<LivingDamageEvent.Post> observe = event -> {
				if (event.getEntity() == target) {
					events.add(event);
				}
			};
			NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, observe);
			try {
				var colors = List.of(LcDamageType.PHYSICS, LcDamageType.SPIRIT, LcDamageType.EROSION, LcDamageType.THE_SOUL);
				assertTrue(MultiDamageUtil.dispatch(level, target, level.damageSources().generic(), MultiDamageUtil.parts(colors, 3)));
				assertEquals(5, events.size());
				assertEquals(colors, events.subList(0, 4).stream().map(event -> LcDamageType.resolveExplicit(event.getSource())).toList());
				assertTrue(events.getLast().getSource().is(LcDamageTypes.SOUL_COMPENSATION));
				assertEquals(2, events.getLast().getHealthDamage(), 0.001);
				assertEquals(0, LcDamageUtil.getTheSoul(target));
				assertTrue(target.isAlive());
			} finally {
				NeoForge.EVENT_BUS.unregister(observe);
			}
		} finally {
			target.discard();
		}
	}

	@Test
	void poweredRoomAwakensSpecimenAndSettlesZeroCounterWork() {
		var level = server.overworld();
		var player = server.createPlayer("Supervisor");
		var base = new BlockPos(8, -59, 8);
		server.loadTickingChunk(base);
		buildRoomShell(base);
		var window = base.offset(6, 1, 3);
		level.setBlockAndUpdate(window, LcBlocks.BLAST_OBSERVATION_WINDOW.get().defaultBlockState()
				.setValue(ObservationWindowBlock.FACING, Direction.EAST));
		var exterior = window.getCenter().add(1, 0, 0);
		var interior = window.getCenter().add(-1, 0, 0);
		assertEquals(HitResult.Type.MISS, ContainmentSight.clip(level, exterior, interior,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player).getType());
		assertEquals(window, ContainmentSight.clip(level, interior, exterior,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player).getBlockPos());

		var gate = base.offset(3, 0, 0);
		var gateState = LcBlocks.QLIPHOTH_ENERGY_GATE.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(ContainmentGateBlock.LARGE, true);
		level.setBlockAndUpdate(gate, gateState);
		for (int part = 1; part < 6; part++) {
			level.setBlockAndUpdate(ContainmentGateBlock.cell(gate, Direction.SOUTH, part),
					ContainmentGateBlock.partState(Direction.SOUTH, part));
		}
		level.setBlockAndUpdate(gate.above(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
		var suppressor = base.offset(6, 0, 4);
		level.setBlockAndUpdate(suppressor, LcBlocks.QLIPHOTH_SUPPRESSOR.get().defaultBlockState());
		level.setBlockAndUpdate(suppressor.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		var corePos = base.offset(0, 0, 3);
		level.setBlockAndUpdate(corePos,
				LcBlocks.CONTAINMENT_CORE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		var core = assertInstanceOf(ContainmentCoreBlockEntity.class, level.getBlockEntity(corePos));
		core.assignSupervisor(level, player.getUUID());
		assertTrue(core.hasPoweredSuppressor(level), () -> core.refreshRoom(level).status().name());
		assertTrue(LcBlocks.QLIPHOTH_ENERGY_GATE.get().energyField(level, gate, level.getBlockState(gate)));
		var console = base.offset(1, 0, -2);
		level.setBlockAndUpdate(console, LcBlocks.FACILITY_CONSOLE.get().defaultBlockState());
		assertInstanceOf(FacilityStationBlockEntity.class, level.getBlockEntity(console)).bind(core.facilityId());
		var terminal = base.offset(5, 0, -2);
		level.setBlockAndUpdate(terminal, LcBlocks.WORK_TERMINAL.get().defaultBlockState());
		assertInstanceOf(FacilityStationBlockEntity.class, level.getBlockEntity(terminal)).bind(core.unitId());

		var ledger = FacilitySavedData.get(server);
		var specimen = awaken(core, "one_sin_and_hundreds_of_good_deeds", DangerLevel.ZAYIN);
		var live = ledger.specimen(core.facilityId(), specimen).orElseThrow();
		var target = assertInstanceOf(StandInAbnormalityEntity.class, level.getEntity(live.entity().orElseThrow()));
		target.setNoAi(true);
		var teleport = new EntityTeleportEvent.EnderEntity(target, gate.getX(), gate.getY(), gate.getZ() - 2);
		NeoForge.EVENT_BUS.post(teleport);
		assertTrue(teleport.isCanceled());

		player.setPos(gate.getX() + 0.5, gate.getY(), gate.getZ() - 1.5);
		player.getAttribute(LcAttributes.WORK_SUCCESS_RATE).setBaseValue(100);
		player.getAttribute(LcAttributes.WORK_SPEED).setBaseValue(100);
		player.setHealth(10);
		assertTrue(FacilityStations.beginShift(player, console, 20));
		assertTrue(FacilityStations.queue(player, terminal, WorkType.ATTACHMENT));
		player.setPos(base.getX() + 3.5, base.getY(), base.getZ() + 3.5);
		long beforeTick = level.getGameTime();
		server.tick(205);
		assertEquals(beforeTick + 205, level.getGameTime());
		assertEquals(10, ledger.facility(core.facilityId()).orElseThrow().pendingShiftEnergy());
		assertEquals(11, player.getHealth());
		assertEquals(0, ledger.specimen(core.facilityId(), specimen).orElseThrow().qliphoth());
		assertEquals(0, ledger.suppressorCooldown(core.unitId()));

		employeeCrossesBothAirlockDoors(player, core, gate, terminal);
		suppressorOffsetsNegativeWork(player, core, base.offset(16, 0, 0));
		toolsSettleAndReturnTokens(player, core, base);
	}

	private static UUID awaken(ContainmentCoreBlockEntity core, String name, DangerLevel danger) {
		var level = server.overworld();
		var ledger = FacilitySavedData.get(server);
		var key = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(name));
		var id = UUID.randomUUID();
		var unit = GlobalPos.of(level.dimension(), core.getBlockPos());
		assertTrue(ledger.addSpecimen(core.facilityId(), id, new SpecimenData(key, SpecimenState.DORMANT_EGG, 0, 1,
				Optional.of(unit), Optional.empty(), Optional.empty(), 0, 0, 0, 0).withUnitId(core.unitId())));
		var egg = ledger.specimen(core.facilityId(), id).orElseThrow();
		assertTrue(core.awaken(level, new DormantEggData(key, id, egg.claimVersion(), false,
				Optional.of(unit), Optional.of(core.unitId())), danger), () -> core.refreshRoom(level).status().name());
		return id;
	}

	private static void buildRoomShell(BlockPos base) {
		var level = server.overworld();
		for (var position : BlockPos.betweenClosed(base.below(), base.offset(6, 4, 6))) {
			if (position.getX() == base.getX() || position.getX() == base.getX() + 6
					|| position.getY() == base.getY() - 1 || position.getY() == base.getY() + 4
					|| position.getZ() == base.getZ() || position.getZ() == base.getZ() + 6) {
				level.setBlockAndUpdate(position, Blocks.OBSIDIAN.defaultBlockState());
			}
		}
	}

	private static ContainmentCoreBlockEntity prepareAdditionalRoom(ServerPlayer player, ContainmentCoreBlockEntity source,
	                                                             BlockPos base) {
		var level = server.overworld();
		server.loadTickingChunk(base);
		buildRoomShell(base);
		var door = base.offset(3, 0, 0);
		var state = LcBlocks.HEAVY_BLAST_DOOR.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
		level.setBlock(door, state, 2);
		level.setBlockAndUpdate(door.above(), state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		var corePos = base.offset(0, 0, 3);
		level.setBlockAndUpdate(corePos,
				LcBlocks.CONTAINMENT_CORE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		var core = assertInstanceOf(ContainmentCoreBlockEntity.class, level.getBlockEntity(corePos));
		core.assignSupervisor(level, player.getUUID());
		assertTrue(core.joinFacility(level, source));
		var terminal = corePos.east(2);
		level.setBlockAndUpdate(terminal, LcBlocks.WORK_TERMINAL.get().defaultBlockState());
		assertInstanceOf(FacilityStationBlockEntity.class, level.getBlockEntity(terminal)).bind(core.unitId());
		return core;
	}

	private static void suppressorOffsetsNegativeWork(ServerPlayer player, ContainmentCoreBlockEntity source, BlockPos base) {
		var level = server.overworld();
		var core = prepareAdditionalRoom(player, source, base);
		var suppressor = base.offset(6, 0, 4);
		level.setBlockAndUpdate(suppressor, LcBlocks.QLIPHOTH_SUPPRESSOR.get().defaultBlockState());
		level.setBlockAndUpdate(suppressor.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		var id = awaken(core, "old_lady", DangerLevel.TETH);
		var ledger = FacilitySavedData.get(server);
		var specimen = ledger.specimen(core.facilityId(), id).orElseThrow();
		var target = assertInstanceOf(StandInAbnormalityEntity.class, level.getEntity(specimen.entity().orElseThrow()));
		target.setNoAi(true);
		assertTrue(specimen.qliphoth() > 0);
		assertEquals(0, ledger.suppressorCooldown(core.unitId()));
		player.setPos(base.getX() + 3.5, base.getY(), base.getZ() - 1.5);
		player.getAttribute(LcAttributes.WORK_SUCCESS_RATE).setBaseValue(-100);
		assertTrue(FacilityStations.queue(player, core.getBlockPos().east(2), WorkType.ATTACHMENT));
		player.setPos(base.getX() + 3.5, base.getY(), base.getZ() + 3.5);
		for (int tick = 0; tick < 205 && ledger.suppressorCooldown(core.unitId()) == 0; tick++) {
			server.tick(1);
		}
		assertEquals(specimen.qliphoth(), ledger.specimen(core.facilityId(), id).orElseThrow().qliphoth());
		assertEquals(level.getGameTime() + QliphothSuppressorBlock.COOLDOWN_TICKS, ledger.suppressorCooldown(core.unitId()));
	}

	private static void toolsSettleAndReturnTokens(ServerPlayer player, ContainmentCoreBlockEntity source, BlockPos base) {
		var ledger = FacilitySavedData.get(server);
		var instantCore = prepareAdditionalRoom(player, source, base.offset(-16, 0, 0));
		var instant = awaken(instantCore, "giant_tree_sap", DangerLevel.HE);
		var instantTerminal = instantCore.getBlockPos().east(2);
		moveNearToolTerminal(player, instantTerminal);
		player.setHealth(8);
		assertTrue(FacilityStations.useTool(player, instantTerminal, instant));
		assertEquals(14, player.getHealth());
		assertFalse(FacilityStations.useTool(player, instantTerminal, instant));

		var channelCore = prepareAdditionalRoom(player, source, base.offset(0, 0, 16));
		var channelled = awaken(channelCore, "theresia", DangerLevel.TETH);
		var channelTerminal = channelCore.getBlockPos().east(2);
		moveNearToolTerminal(player, channelTerminal);
		var channelTag = Lobecorp.id("state.theresia");
		assertTrue(FacilityStations.useTool(player, channelTerminal, channelled));
		assertTrue(EntityStateTags.has(player, channelTag));
		server.tick(2);
		assertTrue(EntityStateTags.has(player, channelTag));
		assertTrue(FacilityStations.useTool(player, channelTerminal, channelled));
		assertEquals(16, player.getHealth());
		assertFalse(EntityStateTags.has(player, channelTag));

		var borrowedCore = prepareAdditionalRoom(player, source, base.offset(0, 0, -16));
		var borrowed = awaken(borrowedCore, "luminous_bracelet", DangerLevel.TETH);
		var borrowedTerminal = borrowedCore.getBlockPos().east(2);
		moveNearToolTerminal(player, borrowedTerminal);
		var borrowedTag = Lobecorp.id("state.luminous_bracelet");
		assertTrue(FacilityStations.useTool(player, borrowedTerminal, borrowed));
		assertTrue(EntityStateTags.has(player, borrowedTag));
		assertTrue(hasBorrowedToken(player));
		server.tick(1799);
		assertTrue(hasBorrowedToken(player));
		assertEquals(Optional.of(player.getUUID()), ledger.specimen(borrowedCore.facilityId(), borrowed).orElseThrow().behavior().holder());
		server.tick(1);
		assertTrue(ledger.specimen(borrowedCore.facilityId(), borrowed).orElseThrow().behavior().holder().isEmpty());
		assertFalse(EntityStateTags.has(player, borrowedTag));
		assertFalse(hasBorrowedToken(player));
	}

	private static void moveNearToolTerminal(ServerPlayer player, BlockPos terminal) {
		player.setPos(terminal.getX() + 1.5, terminal.getY(), terminal.getZ() + 0.5);
	}

	private static boolean hasBorrowedToken(ServerPlayer player) {
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).has(LcDataComponents.BORROWED_ABNORMALITY_TOOL.get())) {
				return true;
			}
		}
		return false;
	}

	private static void employeeCrossesBothAirlockDoors(ServerPlayer supervisor, ContainmentCoreBlockEntity core,
	                                                  BlockPos inner, BlockPos terminal) {
		var level = server.overworld();
		var outer = inner.north(3);
		for (var position : BlockPos.betweenClosed(outer.offset(-1, -1, -2), inner.offset(1, -1, -1))) {
			level.setBlockAndUpdate(position, Blocks.OBSIDIAN.defaultBlockState());
		}
		for (var position : BlockPos.betweenClosed(outer.offset(-1, 0, -2), inner.offset(1, 2, -1))) {
			if (position.getX() != outer.getX() || position.getY() == outer.getY() + 2) {
				level.setBlockAndUpdate(position, Blocks.OBSIDIAN.defaultBlockState());
			}
		}
		var outerState = LcBlocks.AIRTIGHT_DOOR.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
		level.setBlock(outer, outerState, 2);
		level.setBlockAndUpdate(outer.above(), outerState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		assertTrue(core.linkDoor(level, inner, level.getBlockState(inner)));
		assertTrue(core.linkDoor(level, outer, level.getBlockState(outer)));
		assertTrue(FacilitySavedData.get(server).pairAirlock(core.unitId(),
				GlobalPos.of(level.dimension(), inner), GlobalPos.of(level.dimension(), outer)));
		var employee = LcEntityTypes.FACILITY_EMPLOYEE.get().create(level, EntitySpawnReason.COMMAND);
		employee.hire(core.facilityId(), supervisor.getUUID());
		employee.getAttribute(LcAttributes.WORK_SUCCESS_RATE).setBaseValue(100);
		employee.getAttribute(LcAttributes.WORK_SPEED).setBaseValue(100);
		employee.setPos(outer.getX() + 0.5, outer.getY(), outer.getZ() - 1.5);
		assertTrue(level.addFreshEntity(employee));
		try {
			assertTrue(FacilityStations.assignEmployee(supervisor, terminal, employee.getUUID(), WorkType.ATTACHMENT));
			boolean entered = false;
			boolean leaving = false;
			boolean wasOuterOpen = false;
			boolean wasInnerOpen = false;
			var inbound = new ArrayList<BlockPos>();
			var outbound = new ArrayList<BlockPos>();
			for (int tick = 0; tick < 900 && !employee.available(); tick++) {
				server.tick(1);
				if (employee.readyToWork()) {
					assertTrue(core.containsInterior(level, employee.blockPosition()));
					entered = true;
				}
				leaving |= employee.exiting();
				boolean outerOpen = level.getBlockState(outer).getValue(BlockStateProperties.OPEN);
				boolean innerOpen = level.getBlockState(inner).getValue(BlockStateProperties.OPEN);
				assertFalse(innerOpen && outerOpen);
				var openings = leaving ? outbound : inbound;
				if (outerOpen && !wasOuterOpen) {
					openings.add(outer);
				}
				if (innerOpen && !wasInnerOpen) {
					openings.add(inner);
				}
				wasOuterOpen = outerOpen;
				wasInnerOpen = innerOpen;
			}
			assertTrue(entered, "Employee never reached the work area: " + employee.position()
					+ ", entity ticks=" + employee.tickCount + ", inbound openings=" + inbound);
			assertTrue(leaving);
			assertTrue(employee.available(), () -> "Employee did not finish exiting: " + employee.blockPosition());
			assertTrue(employee.blockPosition().getZ() < outer.getZ());
			assertEquals(List.of(outer, inner), inbound);
			assertEquals(List.of(inner, outer), outbound);
		} finally {
			employee.discard();
		}
	}

	private static StandInAbnormalityEntity standIn(String id, int offset) {
		var level = server.overworld();
		var key = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(id));
		var entry = AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get().create(level, EntitySpawnReason.COMMAND);
		entry.bindDefinition(key, LcRegistries.ABNORMALITY.getValue(key.identifier()));
		entry.setNoAi(true);
		entry.setPos(offset + 0.5, -59, 0.5);
		assertTrue(level.addFreshEntity(entry));
		assertEquals(key, entry.definitionKey());
		return entry;
	}
}
