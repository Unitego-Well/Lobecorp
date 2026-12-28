package org.unitego.lobecorp.integration;

import net.minecraft.world.item.CrossbowItem;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import com.google.common.util.concurrent.Uninterruptibles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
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
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.events.ContainmentEvents;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.StandInAppearance;
import org.unitego.lobecorp.world.containment.ToolBehavior;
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
import org.unitego.lobecorp.world.containment.work.PlayerWorkerProfile;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;
import org.unitego.seedoflight.api.combat.SoulType;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("headless-game")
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
		return awaken(core, name, danger, UUID.randomUUID());
	}

	private static UUID awaken(ContainmentCoreBlockEntity core, String name, DangerLevel danger, UUID id) {
		return awaken(core, ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(name)), danger, id);
	}

	private static UUID awaken(ContainmentCoreBlockEntity core, ResourceKey<AbnormalityDefinition> key, DangerLevel danger, UUID id) {
		var level = server.overworld();
		var ledger = FacilitySavedData.get(server);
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

	private static ContainmentCoreBlockEntity prepareAdditionalRoom(ServerPlayer player, @Nullable ContainmentCoreBlockEntity source,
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
		if (source != null) {
			assertTrue(core.joinFacility(level, source));
		}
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
		long energyBefore = ledger.facility(source.facilityId()).orElseThrow().pendingShiftEnergy();
		var instantCore = prepareAdditionalRoom(player, source, base.offset(-16, 0, 0));
		var instant = awaken(instantCore, "giant_tree_sap", DangerLevel.HE);
		var instantTerminal = instantCore.getBlockPos().east(2);
		moveNearToolTerminal(player, instantTerminal);
		player.setHealth(8);
		assertTrue(FacilityStations.useTool(player, instantTerminal, instant));
		assertEquals(14, player.getHealth());
		assertFalse(FacilityStations.useTool(player, instantTerminal, instant));
		var instantSpecimen = ledger.specimen(instantCore.facilityId(), instant).orElseThrow();
		var instantDefinition = ledger.definition(instantSpecimen).orElseThrow();
		var stages = instantDefinition.researchStages();
		assertFalse(FacilityStations.unlock(player, instantTerminal, instantSpecimen.definition(), stages.get(1).id()));
		assertTrue(FacilityStations.unlock(player, instantTerminal, instantSpecimen.definition(), stages.getFirst().id()));
		assertTrue(FacilityStations.unlock(player, instantTerminal, instantSpecimen.definition(), stages.get(1).id()));
		assertFalse(FacilityStations.unlock(player, instantTerminal, instantSpecimen.definition(), stages.get(2).id()));
		server.tick(1);
		assertTrue(FacilityStations.useTool(player, instantTerminal, instant));
		assertTrue(FacilityStations.unlock(player, instantTerminal, instantSpecimen.definition(), stages.get(2).id()));
		player.setHealth(14);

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
		assertEquals(energyBefore, ledger.facility(source.facilityId()).orElseThrow().pendingShiftEnergy());
		var channelSpecimen = ledger.specimen(channelCore.facilityId(), channelled).orElseThrow();
		assertEquals(1, ledger.facility(source.facilityId()).orElseThrow().research(channelSpecimen.definition()).points());
	}

	@Test
	void researchGiftAndPortraitWorkThroughTheFacilityStations() {
		var level = server.overworld();
		var random = mock(RandomSource.class);
		var failedWorkRolls = new AtomicInteger();
		var rolls = new AtomicReference<DoubleSupplier>(() -> {
			failedWorkRolls.incrementAndGet();
			return 0.99;
		});
		when(random.nextDouble()).thenAnswer(call -> rolls.get().getAsDouble());
		var player = server.createPlayer("P4Researcher", random);
		var scorchBase = new BlockPos(72, -59, 8);
		var scorchCore = prepareAdditionalRoom(player, null, scorchBase);
		var scorch = awaken(scorchCore, "scorched_girl", DangerLevel.TETH);
		var ledger = FacilitySavedData.get(server);
		var facility = scorchCore.facilityId();
		var console = scorchBase.offset(1, 0, -2);
		level.setBlockAndUpdate(console, LcBlocks.FACILITY_CONSOLE.get().defaultBlockState());
		assertInstanceOf(FacilityStationBlockEntity.class, level.getBlockEntity(console)).bind(facility);
		placeOutside(player, scorchBase);
		assertTrue(FacilityStations.beginShift(player, console, 100));

		portraitRedirectsFirstFailedBox(player, scorchBase, scorchCore, failedWorkRolls);
		var teddyBase = scorchBase.offset(16, 0, 0);
		var teddyCore = prepareAdditionalRoom(player, scorchCore, teddyBase);
		var teddy = awaken(teddyCore, "happy_teddy_bear", DangerLevel.HE);
		freezeSpecimen(ledger, facility, teddy);
		var teddyData = ledger.specimen(facility, teddy).orElseThrow();
		var definition = ledger.definition(teddyData).orElseThrow();
		CurioFixture.equip(player, EgoCuriosItems.BEAR_PAWS.get(), true);
		CurioFixture.equip(player, EgoCuriosItems.COMPREHENSION_EYE.get(), true);
		assertEquals(1, player.getAttributeValue(LcAttributes.WORK_SUCCESS_RATE), 0.001);
		assertEquals(2, player.getAttributeValue(LcAttributes.WORK_SPEED), 0.001);
		var profile = new PlayerWorkerProfile(player);
		assertEquals(0.81, profile.chance(WorkType.ATTACHMENT, teddyData.definition(), definition), 0.001);
		rolls.set(() -> 0.805);
		workAt(player, teddyBase, teddyCore, WorkType.ATTACHMENT);
		server.tick(274);
		assertEquals(0, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
		rolls.set(() -> 0.04);
		server.tick(1);
		assertEquals(definition.boxCount(), ledger.facility(facility).orElseThrow().pendingShiftEnergy());
		assertTrue(player.getInventory().contains(new ItemStack(EgoCuriosItems.BEAR_PAWS.get())));

		rolls.set(() -> 0.0);
		for (int shiftWork = 0; shiftWork < 2; shiftWork++) {
			workAt(player, teddyBase, teddyCore, WorkType.ATTACHMENT);
			server.tick(280);
		}
		craftFacilityBlueprint(player, ledger, teddyBase, teddyCore, teddyData.definition());
		assertEquals(0, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
		rewindFacilityMeltdown(player, scorchCore, scorch, console, scorchBase);
	}

	private static void portraitRedirectsFirstFailedBox(ServerPlayer player, BlockPos base, ContainmentCoreBlockEntity core,
	                                                   AtomicInteger workRolls) {
		var level = server.overworld();
		var ledger = FacilitySavedData.get(server);
		freezeSpecimen(ledger, core.facilityId(), core.specimenId());
		var portraitCore = prepareAdditionalRoom(player, core, base.offset(-16, 0, 0));
		var portrait = awaken(portraitCore, "portrait_of_another_world", DangerLevel.HE);
		var employee = LcEntityTypes.FACILITY_EMPLOYEE.get().create(level, EntitySpawnReason.COMMAND);
		employee.hire(core.facilityId(), player.getUUID());
		employee.setNoAi(true);
		employee.setPos(base.getX() + 0.5, base.getY(), base.getZ() - 3.5);
		assertTrue(level.addFreshEntity(employee));
		try {
			var portraitTerminal = portraitCore.getBlockPos().east(2);
			moveNearToolTerminal(player, portraitTerminal);
			assertTrue(FacilityStations.useTool(player, portraitTerminal, portrait));
			assertTrue(player.getData(LcAttachmentTypes.PORTRAIT_BOND).isPresent());
			float employeeHealth = employee.getHealth();
			float playerHealth = player.getHealth();
			workAt(player, base, core, WorkType.REPRESSION);
			for (int tick = 0; tick < 40 && employee.getHealth() == employeeHealth; tick++) {
				server.tick(1);
			}
			assertTrue(employee.getHealth() < employeeHealth, () -> "rolls=" + workRolls.get()
					+ ", bondPresent=" + player.getData(LcAttachmentTypes.PORTRAIT_BOND).isPresent()
					+ ", employeeHealth=" + employee.getHealth() + ", playerHealth=" + player.getHealth()
					+ ", room=" + core.refreshRoom(level).status());
			assertEquals(playerHealth, player.getHealth());
			assertTrue(player.getData(LcAttachmentTypes.PORTRAIT_BOND).isEmpty());
			placeOutside(player, base);
			server.tick(1);
		} finally {
			employee.discard();
		}
	}

	private static void craftFacilityBlueprint(ServerPlayer player, FacilitySavedData ledger, BlockPos base,
	                                           ContainmentCoreBlockEntity core, ResourceKey<AbnormalityDefinition> species) {
		var level = server.overworld();
		var terminal = core.getBlockPos().east(2);
		var definition = LcRegistries.ABNORMALITY.getValue(species.identifier());
		for (var stage : definition.researchStages().subList(0, 3)) {
			assertTrue(FacilityStations.unlock(player, terminal, species, stage.id()));
		}
		var blueprintId = definition.researchStages().get(2).blueprints().stream().sorted().findFirst().orElseThrow();
		var blueprint = definition.blueprints().get(blueprintId);
		var bench = terminal.south(3);
		level.setBlockAndUpdate(bench, LcBlocks.EGO_RESEARCH_BENCH.get().defaultBlockState());
		assertInstanceOf(FacilityStationBlockEntity.class, level.getBlockEntity(bench)).bind(core.facilityId());
		var material = blueprint.ingredients().getFirst();
		player.getInventory().setItem(8, new ItemStack(material.item(), material.count() + 1));
		long earned = ledger.settleShift(core.facilityId());
		assertEquals(definition.boxCount() * 3L, earned);
		assertTrue(earned < blueprint.energyCost());
		assertFalse(FacilityStations.research(player, bench, species, blueprintId));
		assertEquals(material.count() + 1, player.getInventory().getItem(8).getCount());
		assertEquals(earned, ledger.facility(core.facilityId()).orElseThrow().settledEnergy());

		long deficit = blueprint.energyCost() - earned;
		assertTrue(ledger.beginShift(core.facilityId(), deficit, level.getGameTime(), 2400));
		for (long work = 0; work < Math.ceilDiv(deficit, definition.boxCount()); work++) {
			workAt(player, base, core, WorkType.ATTACHMENT);
			server.tick(280);
		}
		earned += ledger.settleShift(core.facilityId());
		assertTrue(earned >= blueprint.energyCost());
		assertTrue(FacilityStations.research(player, bench, species, blueprintId));
		assertEquals(1, player.getInventory().getItem(8).getCount());
		assertTrue(player.getInventory().contains(new ItemStack(blueprint.output())));
		assertEquals(earned - blueprint.energyCost(), ledger.facility(core.facilityId()).orElseThrow().settledEnergy());
	}

	private static void rewindFacilityMeltdown(ServerPlayer player, ContainmentCoreBlockEntity core, UUID specimen,
	                                           BlockPos console, BlockPos base) {
		var ledger = FacilitySavedData.get(server);
		var clockCore = prepareAdditionalRoom(player, core, base.offset(0, 0, 16));
		var clock = awaken(clockCore, "backward_clock", DangerLevel.WAW);
		placeOutside(player, base);
		assertTrue(FacilityStations.beginShift(player, console, 100));
		var terminal = clockCore.getBlockPos().east(2);
		moveNearToolTerminal(player, terminal);
		for (int charge = 0; charge < 3; charge++) {
			assertTrue(FacilityStations.useTool(player, terminal, clock));
			server.tick(200);
		}
		var current = ledger.specimen(core.facilityId(), specimen).orElseThrow();
		assertTrue(ledger.tryTransitionSpecimen(core.facilityId(), specimen, current.state(), current.claimVersion(),
				current.withMeltdown(server.overworld().getGameTime() + 100)));
		assertTrue(FacilityStations.useTool(player, terminal, clock));
		assertEquals(0, ledger.specimen(core.facilityId(), specimen).orElseThrow().meltdownExpireGameTime());
		assertEquals(0, ledger.specimen(core.facilityId(), clock).orElseThrow().behavior().charge());
	}

	private static void freezeSpecimen(FacilitySavedData ledger, UUID facility, UUID specimen) {
		var data = ledger.specimen(facility, specimen).orElseThrow();
		var entity = server.overworld().getEntity(data.entity().orElseThrow());
		assertInstanceOf(StandInAbnormalityEntity.class, entity).setNoAi(true);
	}

	private static void workAt(ServerPlayer player, BlockPos base, ContainmentCoreBlockEntity core, WorkType type) {
		placeOutside(player, base);
		assertTrue(FacilityStations.queue(player, core.getBlockPos().east(2), type));
		player.setPos(base.getX() + 3.5, base.getY(), base.getZ() + 3.5);
	}

	private static void placeOutside(ServerPlayer player, BlockPos base) {
		player.setPos(base.getX() + 3.5, base.getY(), base.getZ() - 1.5);
	}

	@Test
	void powerConversionPaysOnlyForDamageTheWorkerSurvives() {
		var player = server.createDamageablePlayer("PowerWorker");
		var core = beginPowerConversion(player, new BlockPos(152, -59, 8), UUID.randomUUID());
		var facility = core.facilityId();
		var ledger = FacilitySavedData.get(server);
		player.setHealth(20);
		server.tick(40);
		assertEquals(18, player.getHealth());
		assertEquals(4, ledger.facility(facility).orElseThrow().pendingShiftEnergy());

		player.invulnerableTime = 0;
		player.getAttribute(LcAttributes.PHYSICS_DEFENSE).setBaseValue(100);
		server.tick(40);
		assertEquals(18, player.getHealth());
		assertEquals(4, ledger.facility(facility).orElseThrow().pendingShiftEnergy());

		player.invulnerableTime = 0;
		player.getAttribute(LcAttributes.PHYSICS_DEFENSE).setBaseValue(0);
		player.setHealth(1);
		server.tick(40);
		assertFalse(player.isAlive());
		assertEquals(4, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
	}

	@Test
	void powerConversionPaysForAbsorptionWithoutHealthLoss() {
		var player = server.createDamageablePlayer("AbsorptionWorker");
		var core = beginPowerConversion(player, new BlockPos(248, -59, 8), UUID.randomUUID());
		player.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);
		player.setAbsorptionAmount(4);
		float health = player.getHealth();
		server.tick(40);
		assertEquals(health, player.getHealth());
		assertEquals(2, player.getAbsorptionAmount());
		assertEquals(4, FacilitySavedData.get(server).facility(core.facilityId()).orElseThrow().pendingShiftEnergy());
	}

	@Test
	void powerConversionPaysWhenTheTotemPreventsDeath() {
		var player = server.createDamageablePlayer("TotemWorker");
		var core = beginPowerConversion(player, new BlockPos(264, -59, 8), UUID.randomUUID());
		player.setHealth(1);
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		server.tick(40);
		assertTrue(player.isAlive());
		assertEquals(1, player.getHealth());
		assertTrue(player.getOffhandItem().isEmpty());
		assertEquals(4, FacilitySavedData.get(server).facility(core.facilityId()).orElseThrow().pendingShiftEnergy());
	}

	@Test
	void lethalConversionClearsBothLeasesWithoutInterruptingTheServerTick() {
		var level = server.overworld();
		var player = server.createDamageablePlayer("TwoLeasesWorker");
		var base = new BlockPos(280, -59, 8);
		var conversion = new UUID(0, 1);
		var borrowed = new UUID(0, 14);
		var core = prepareAdditionalRoom(player, null, base);
		awaken(core, "we_can_change_anything", DangerLevel.ZAYIN, conversion);
		var borrowCore = prepareAdditionalRoom(player, core, base.offset(0, 0, 16));
		awaken(borrowCore, "luminous_bracelet", DangerLevel.TETH, borrowed);
		var ledger = FacilitySavedData.get(server);
		assertTrue(ledger.beginShift(core.facilityId(), 20, level.getGameTime(), 2400));
		var borrowTerminal = borrowCore.getBlockPos().east(2);
		moveNearToolTerminal(player, borrowTerminal);
		assertTrue(FacilityStations.useTool(player, borrowTerminal, borrowed));
		var conversionTerminal = core.getBlockPos().east(2);
		moveNearToolTerminal(player, conversionTerminal);
		assertTrue(FacilityStations.useTool(player, conversionTerminal, conversion));
		var held = ledger.heldTools();
		assertTrue(held.contains(conversion) && held.contains(borrowed) && held.indexOf(conversion) < held.indexOf(borrowed));
		player.setHealth(1);
		long before = level.getGameTime();
		server.tick(41);
		assertEquals(before + 41, level.getGameTime());
		assertFalse(player.isAlive());
		assertTrue(ledger.specimen(core.facilityId(), conversion).orElseThrow().behavior().holder().isEmpty());
		assertTrue(ledger.specimen(core.facilityId(), borrowed).orElseThrow().behavior().holder().isEmpty());
		assertFalse(hasBorrowedToken(player));
		assertEquals(0, ledger.facility(core.facilityId()).orElseThrow().pendingShiftEnergy());
	}

	private static ContainmentCoreBlockEntity beginPowerConversion(ServerPlayer player, BlockPos base, UUID tool) {
		var core = prepareAdditionalRoom(player, null, base);
		awaken(core, "we_can_change_anything", DangerLevel.ZAYIN, tool);
		var ledger = FacilitySavedData.get(server);
		assertTrue(ledger.beginShift(core.facilityId(), 20, server.overworld().getGameTime(), 2400));
		var terminal = core.getBlockPos().east(2);
		moveNearToolTerminal(player, terminal);
		assertTrue(FacilityStations.useTool(player, terminal, tool));
		return core;
	}

	@Test
	void droppingResearchNotesRecomputesRemainingWorkWithoutLosingProgress() {
		var level = server.overworld();
		var random = mock(RandomSource.class);
		when(random.nextDouble()).thenReturn(0D);
		var player = server.createPlayer("NotesWorker", random);
		var base = new BlockPos(184, -59, 8);
		var workingCore = prepareAdditionalRoom(player, null, base);
		var bear = awaken(workingCore, "happy_teddy_bear", DangerLevel.HE);
		var facility = workingCore.facilityId();
		var ledger = FacilitySavedData.get(server);
		freezeSpecimen(ledger, facility, bear);

		var notesCore = prepareAdditionalRoom(player, workingCore, base.offset(0, 0, 16));
		var notes = awaken(notesCore, "notes_from_a_crazed_researcher", DangerLevel.HE);
		assertTrue(ledger.beginShift(facility, 20, level.getGameTime(), 2400));
		var terminal = notesCore.getBlockPos().east(2);
		moveNearToolTerminal(player, terminal);
		assertTrue(FacilityStations.useTool(player, terminal, notes));
		var profile = new PlayerWorkerProfile(player);
		assertEquals(252, profile.duration());
		workAt(player, base, workingCore, WorkType.ATTACHMENT);
		server.tick(11);
		removeBorrowedToken(player, notes);
		server.tick(242);
		assertEquals(280, profile.duration());
		assertEquals(0, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
		server.tick(26);
		assertEquals(0, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
		server.tick(1);
		assertEquals(15, ledger.facility(facility).orElseThrow().pendingShiftEnergy());
	}

	@Test
	void behaviorAdjustmentEndsImmediatelyOnlyAfterTheLastValidLease() {
		var level = server.overworld();
		var player = server.createPlayer("AdjustmentWorker");
		var base = new BlockPos(216, -59, 8);
		var firstCore = prepareAdditionalRoom(player, null, base);
		var secondCore = prepareAdditionalRoom(player, firstCore, base.offset(0, 0, 16));
		var first = awaken(firstCore, "behavior_adjustment", DangerLevel.TETH);
		var second = awaken(secondCore, "behavior_adjustment", DangerLevel.TETH);
		var ledger = FacilitySavedData.get(server);
		assertTrue(ledger.beginShift(firstCore.facilityId(), 20, level.getGameTime(), 2400));
		var firstTerminal = firstCore.getBlockPos().east(2);
		var secondTerminal = secondCore.getBlockPos().east(2);
		double movement = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
		double attackSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);

		moveNearToolTerminal(player, firstTerminal);
		assertTrue(FacilityStations.useTool(player, firstTerminal, first));
		moveNearToolTerminal(player, secondTerminal);
		assertTrue(FacilityStations.useTool(player, secondTerminal, second));
		server.tick(1);
		moveNearToolTerminal(player, firstTerminal);
		assertTrue(FacilityStations.useTool(player, firstTerminal, first));
		assertTrue(player.hasEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT));
		assertEquals(movement * 1.15, player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.001);
		assertEquals(attackSpeed * 1.15, player.getAttributeValue(Attributes.ATTACK_SPEED), 0.001);
		removeBorrowedToken(player, second);
		ToolBehavior.tick(server, null);
		assertFalse(player.hasEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT));
		assertEquals(movement, player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.001);
		assertEquals(attackSpeed, player.getAttributeValue(Attributes.ATTACK_SPEED), 0.001);

		assertTrue(FacilityStations.useTool(player, firstTerminal, first));
		server.tick(1);
		assertTrue(FacilityStations.useTool(player, firstTerminal, first));
		assertFalse(player.hasEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT));
	}

	private static void removeBorrowedToken(ServerPlayer player, UUID specimen) {
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			var token = inventory.getItem(slot).get(LcDataComponents.BORROWED_ABNORMALITY_TOOL.get());
			if (token != null && token.specimen().equals(specimen)) {
				inventory.removeItemNoUpdate(slot);
				return;
			}
		}
		throw new AssertionError("Borrowed specimen token is missing");
	}

	@Test
	void reinforcementIncreasesActualMeleeAndCrossbowHitDamage() {
		var level = server.overworld();
		var random = mock(RandomSource.class);
		when(random.nextDouble()).thenReturn(0D);
		var player = server.createPlayer("Reinforcer", random);
		var base = new BlockPos(120, -59, 8);
		var core = prepareAdditionalRoom(player, null, base);
		var faith = awaken(core, "old_faith_and_promise", DangerLevel.ZAYIN);
		var ledger = FacilitySavedData.get(server);
		assertTrue(ledger.beginShift(core.facilityId(), 20, level.getGameTime(), 2400));
		var terminal = core.getBlockPos().east(2);
		moveNearToolTerminal(player, terminal);
		var field = base.offset(0, 0, 16);
		server.loadTickingChunk(field);
		var shooter = LcEntityTypes.FACILITY_EMPLOYEE.get().create(level, EntitySpawnReason.COMMAND);
		shooter.setNoAi(true);
		shooter.setPos(field.getX() + 0.5, field.getY(), field.getZ() + 0.5);
		assertTrue(level.addFreshEntity(shooter));
		try {
			var melee = new ItemStack(EgoWeaponItems.STANDARD_TRAINING_EGO.get());
			shooter.setItemSlot(EquipmentSlot.MAINHAND, melee.copy());
			server.tick(1);
			var plainMelee = meleeDamage(shooter, field);
			player.setItemSlot(EquipmentSlot.MAINHAND, melee);
			assertTrue(FacilityStations.useTool(player, terminal, faith));
			assertEquals(1, melee.get(LcDataComponents.EGO_REINFORCEMENT.get()));
			shooter.setItemSlot(EquipmentSlot.MAINHAND, melee.copy());
			server.tick(1);
			assertTrue(meleeDamage(shooter, field) > plainMelee);

			var crossbow = new ItemStack(EgoWeaponItems.SCREAMING_WEDGE.get());
			var plainArrow = arrowDamage(shooter, field, crossbow.copy());
			player.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
			assertTrue(FacilityStations.useTool(player, terminal, faith));
			assertEquals(1, crossbow.get(LcDataComponents.EGO_REINFORCEMENT.get()));
			assertTrue(arrowDamage(shooter, field, crossbow.copy()) > plainArrow);
		} finally {
			shooter.discard();
		}
	}

	private static float meleeDamage(LivingEntity attacker, BlockPos field) {
		var target = damageTarget(field.south(2));
		try {
			var weapon = EgoWeaponItems.STANDARD_TRAINING_EGO.get();
			float rationality = LcDamageUtil.getRationality(target);
			assertTrue(EgoWeaponUtil.damage(attacker, target, IEgoWeapon.require(weapon),
					HandAttackAttributeUtil.damage(attacker, InteractionHand.MAIN_HAND), false));
			return rationality - LcDamageUtil.getRationality(target);
		} finally {
			target.discard();
		}
	}

	private static float arrowDamage(LivingEntity attacker, BlockPos field, ItemStack stack) {
		var level = server.overworld();
		var target = damageTarget(field.south(5));
		try {
			attacker.setItemSlot(EquipmentSlot.MAINHAND, stack);
			server.tick(1);
			stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
			var crossbow = assertInstanceOf(CrossbowItem.class, stack.getItem());
			crossbow.performShooting(level, attacker, InteractionHand.MAIN_HAND, stack, 3.15F, 0, target);
			for (int tick = 0; tick < 8 && target.getHealth() == target.getMaxHealth(); tick++) {
				server.tick(1);
			}
			assertTrue(target.getHealth() < target.getMaxHealth());
			return target.getMaxHealth() - target.getHealth();
		} finally {
			target.discard();
		}
	}

	private static LivingEntity damageTarget(BlockPos position) {
		var level = server.overworld();
		var target = EntityType.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		target.setNoAi(true);
		target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		target.setHealth(100);
		target.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
		assertTrue(level.addFreshEntity(target));
		return target;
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
		var key = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(id));
		return standIn(key, offset);
	}

	@Test
	void containmentSpecialEventsResolveActualBreachesAndRebindCompletedWork() {
		var level = server.overworld();
		var ledger = FacilitySavedData.get(server);
		var worker = server.createDamageablePlayer("SpecialEventsWorker");
		var base = new BlockPos(280, -59, 0);
		var core = prepareAdditionalRoom(worker, null, base);
		var facilityId = core.facilityId();
		var facility = ledger.facility(facilityId).orElseThrow();
		var birds = new ArrayList<StandInAbnormalityEntity>();
		int offset = 288;
		server.loadTickingChunk(new BlockPos(offset, -59, 0));
		for (var species : List.of(AbnormalityCatalogEntries.PUNISHING_BIRD, AbnormalityCatalogEntries.BIG_BIRD,
				AbnormalityCatalogEntries.JUDGEMENT_BIRD)) {
			var bird = standIn(species, offset++);
			birds.add(bird);
			bindBreachedSpecimen(ledger, facilityId, species, bird);
		}
		assertEquals(3, facility.threeBirds().orElseThrow().remaining());
		for (var bird : birds) {
			assertTrue(bird.hurtServer(level, level.damageSources().playerAttack(worker), 1_000));
		}
		server.tick(21);
		assertTrue(facility.threeBirds().isEmpty());
		assertEquals(30, facility.research(AbnormalityCatalogEntries.APOCALYPSE_BIRD).points());
		assertEquals(0, facility.pendingShiftEnergy());
		assertEquals(0, facility.settledEnergy());

		checkSwanRetaliation(ledger, facilityId, worker, level.damageSources().playerAttack(worker), offset);
		var maceAttacker = server.createDamageablePlayer("SwanMaceAttacker");
		checkSwanRetaliation(ledger, facilityId, maceAttacker, level.damageSources().mace(maceAttacker), offset);
		var stingAttacker = server.createDamageablePlayer("SwanStingAttacker");
		checkSwanRetaliation(ledger, facilityId, stingAttacker, level.damageSources().sting(stingAttacker), offset);
		var spearAttacker = server.createDamageablePlayer("SwanSpearAttacker");
		checkSwanRetaliation(ledger, facilityId, spearAttacker,
				LcDamageTypes.source(level, DamageTypes.SPEAR, spearAttacker, spearAttacker), offset);
		var ramAttacker = server.createDamageablePlayer("SwanRamAttacker");
		checkSwanRetaliation(ledger, facilityId, ramAttacker, level.damageSources().noAggroMobAttack(ramAttacker), offset);

		var doctor = awaken(core, AbnormalityCatalogEntries.PLAGUE_DOCTOR, DangerLevel.ZAYIN, UUID.randomUUID());
		freezeSpecimen(ledger, facilityId, doctor);
		var original = ledger.specimen(facilityId, doctor).orElseThrow();
		var live = assertInstanceOf(StandInAbnormalityEntity.class, level.getEntity(original.entity().orElseThrow()));
		assertTrue(ledger.beginShift(facilityId, 100, level.getGameTime(), 2_400));
		for (int workerIndex = 0; workerIndex < 11; workerIndex++) {
			var claimVersion = ledger.specimen(facilityId, doctor).orElseThrow().claimVersion();
			assertTrue(ledger.trySettleWork(facilityId, core.unitId(), doctor, claimVersion, 0, 0,
					level.getGameTime(), false, UUID.randomUUID()));
		}
		worker.getAttribute(LcAttributes.WORK_SUCCESS_RATE).setBaseValue(100);
		worker.getAttribute(LcAttributes.WORK_SPEED).setBaseValue(100);
		workAt(worker, base, core, WorkType.ATTACHMENT);
		server.tick(201);
		var converted = ledger.specimen(facilityId, doctor).orElseThrow();
		assertEquals(AbnormalityCatalogEntries.WHITENIGHT, converted.definition());
		assertEquals(SpecimenState.CONTAINED, converted.state());
		assertEquals(original.entity(), converted.entity());
		assertEquals(Optional.of(core.unitId()), converted.unitId());
		assertEquals(3, converted.qliphoth());
		assertEquals(12, converted.behavior().blessedWorkers().size());
		assertEquals(AbnormalityCatalogEntries.WHITENIGHT, live.definitionKey());
		assertEquals(StandInAppearance.THREE_HEADED_GHOST.key(), live.appearanceKey());
		live.bindDefinition(AbnormalityCatalogEntries.PLAGUE_DOCTOR, ledger.definition(original).orElseThrow());
		assertEquals(StandInAppearance.NIGHT_FLIER.key(), live.appearanceKey());
		var reload = new EntityJoinLevelEvent(live, level, true);
		ContainmentEvents.onEntityJoin(reload);
		assertFalse(reload.isCanceled());
		assertEquals(AbnormalityCatalogEntries.WHITENIGHT, live.definitionKey());
		assertEquals(StandInAppearance.THREE_HEADED_GHOST.key(), live.appearanceKey());
	}

	private static void checkSwanRetaliation(FacilitySavedData ledger, UUID facilityId, ServerPlayer worker,
	                                         DamageSource source, int offset) {
		var level = server.overworld();
		var swan = standIn(AbnormalityCatalogEntries.DREAM_OF_A_BLACK_SWAN, offset);
		var swanId = bindBreachedSpecimen(ledger, facilityId, AbnormalityCatalogEntries.DREAM_OF_A_BLACK_SWAN, swan);
		var claim = ledger.specimen(facilityId, swanId).orElseThrow().claimVersion();
		float rationality = LcDamageUtil.getRationality(worker);
		assertTrue(swan.hurtServer(level, source, 2));
		assertEquals(rationality - 3, LcDamageUtil.getRationality(worker), 0.001);
		assertEquals(claim, ledger.specimen(facilityId, swanId).orElseThrow().claimVersion());
		var deadline = ledger.specimen(facilityId, swanId).orElseThrow().behavior().swanCooldownUntil();
		assertEquals(level.getGameTime() + 40, deadline);
		assertTrue(swan.hurtServer(level, level.damageSources().playerAttack(worker), 1_000));
		assertEquals(rationality - 3, LcDamageUtil.getRationality(worker), 0.001);
		server.tick(21);
		assertFalse(ledger.specimen(facilityId, swanId).orElseThrow().state() == SpecimenState.BREACHED);
	}

	private static UUID bindBreachedSpecimen(FacilitySavedData ledger, UUID facility,
	                                          ResourceKey<AbnormalityDefinition> species, StandInAbnormalityEntity standIn) {
		var id = UUID.randomUUID();
		var level = server.overworld();
		var position = GlobalPos.of(level.dimension(), standIn.blockPosition());
		assertTrue(ledger.addSpecimen(facility, id, new SpecimenData(species, SpecimenState.CONTAINED, 1, 1,
				Optional.empty(), Optional.of(standIn.getUUID()), Optional.of(position), 0, 0, 0, 0)));
		ContainmentEvents.bindLiving(standIn, id);
		assertTrue(ledger.triggerBreach(id, level.getGameTime()));
		ContainmentEvents.onBreach(server, id);
		return id;
	}

	private static StandInAbnormalityEntity standIn(ResourceKey<AbnormalityDefinition> key, int offset) {
		var level = server.overworld();
		var entry = AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get().create(level, EntitySpawnReason.COMMAND);
		entry.bindDefinition(key, LcRegistries.ABNORMALITY.getValue(key.identifier()));
		entry.setNoAi(true);
		entry.setPos(offset + 0.5, -59, 0.5);
		assertTrue(level.addFreshEntity(entry));
		assertEquals(key, entry.definitionKey());
		return entry;
	}
}
