package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.MockMakers;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.integration.HeadlessTestServer;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.work.WorkCurios;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.entity.state.EntityStateAttachment;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.item.component.BorrowedToolData;
import org.unitego.lobecorp.world.item.tool.BorrowedAbnormalityToolItem;
import org.unitego.lobecorp.world.containment.ToolBehavior.Effect;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class AbnormalityToolBehaviorTest {
	private static final ResourceKey<AbnormalityDefinition> SPECIES =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.withDefaultNamespace("test_tool"));
	private static final Identifier TAG = EntityStateTags.key("state.tool.test");
	private static final GlobalPos POSITION = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);

	@Test
	void oldSpecimenDecodesAndEveryCopyPreservesBehavior() {
		var legacy = new JsonObject();
		legacy.addProperty("definition", SPECIES.identifier().toString());
		legacy.addProperty("state", "CONTAINED");
		legacy.addProperty("qliphoth", 2);
		legacy.addProperty("stability", 1);
		legacy.addProperty("claim_version", 3);
		var old = SpecimenData.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();
		assertTrue(old.behavior().holder().isEmpty());
		assertEquals(0, old.behavior().charge());
		assertEquals(0, old.behavior().cooldownUntil());
		var behavior = new SpecimenBehaviorState(Optional.of(UUID.randomUUID()), 7, 25, 3, 200);
		var specimen = old.withBehavior(behavior);
		for (var copy : List.of(specimen.withClaimVersion(11), specimen.withWorkResult(1, 4),
				specimen.withState(SpecimenState.REVIVING, Optional.of(POSITION), Optional.empty(),
						Optional.empty(), 50, 0, 0, 1), specimen.withUnitId(UUID.randomUUID()),
				specimen.pendingShellAt(POSITION, 50), specimen.withRecoveryDrop(true), specimen.withMeltdown(100))) {
			assertSame(behavior, copy.behavior());
		}
		var encoded = SpecimenData.CODEC.encodeStart(JsonOps.INSTANCE, specimen).getOrThrow();
		var decoded = SpecimenData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertEquals(behavior.holder(), decoded.behavior().holder());
		assertEquals(7, decoded.behavior().version());
		assertEquals(25, decoded.behavior().started());
		assertEquals(3, decoded.behavior().charge());
		assertEquals(200, decoded.behavior().cooldownUntil());
		assertEquals(3, decoded.behavior().clearHolder().charge());
	}

	@Test
	@Tag("headless-game")
	void mirrorRotatesOnlyBaseVirtuesAndSkinProphecyRefreshesNativeModifiers(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var player = server.createPlayer("ToolWorker");
			var level = server.overworld();
			var ledger = FacilitySavedData.get(server);
			var facility = UUID.randomUUID();
			ledger.createFacility(facility, player.getUUID());
			assertTrue(ledger.beginShift(facility, 20, 0, 2400));
			var mirror = addTool(ledger, facility, "mirror_of_adjustment");
			var skin = addTool(ledger, facility, "skin_prophecy");
			var duplicateSkin = addTool(ledger, facility, "skin_prophecy");
			var virtues = VirtueType.values();
			for (int index = 0; index < virtues.length; index++) {
				Virtues.setPoints(player, virtues[index], 10 * (index + 1));
			}
			var modifier = new AttributeModifier(Lobecorp.id("test_virtue_modifier"), 7, AttributeModifier.Operation.ADD_VALUE);
			player.getAttribute(VirtueType.FORTITUDE.attribute()).addTransientModifier(modifier);
			assertTrue(useTool(ledger, player, facility, mirror));
			assertEquals(List.of(40D, 10D, 20D, 30D), List.of(
					Virtues.basePoints(player, virtues[0]), Virtues.basePoints(player, virtues[1]),
					Virtues.basePoints(player, virtues[2]), Virtues.basePoints(player, virtues[3])));
			assertEquals(47, Virtues.points(player, VirtueType.FORTITUDE));
			var mirrorState = ledger.specimen(facility, mirror).orElseThrow().behavior();
			assertEquals(level.getGameTime() + 1200, mirrorState.cooldownUntil());
			server.tick(1);
			assertFalse(useTool(ledger, player, facility, mirror));
			assertSame(mirrorState, ledger.specimen(facility, mirror).orElseThrow().behavior());

			double sanity = player.getAttributeValue(LcAttributes.MAX_RATIONALITY);
			double spirit = player.getAttributeValue(LcAttributes.SPIRIT_VULNERABLE);
			var initialSkin = ledger.specimen(facility, skin).orElseThrow();
			Consumer<MobEffectEvent.Applicable> rejectsSkin = event -> {
				if (event.getEntity() == player && event.getEffectInstance().is(LcMobEffects.SKIN_PROPHECY)) {
					event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
				}
			};
			NeoForge.EVENT_BUS.addListener(rejectsSkin);
			try {
				assertFalse(useTool(ledger, player, facility, skin));
				assertSame(initialSkin, ledger.specimen(facility, skin).orElseThrow());
				assertEquals(0, ledger.facility(facility).orElseThrow().research(initialSkin.definition()).points());
				assertFalse(player.hasEffect(LcMobEffects.SKIN_PROPHECY));
			} finally {
				NeoForge.EVENT_BUS.unregister(rejectsSkin);
			}
			assertTrue(useTool(ledger, player, facility, skin));
			var duplicateBefore = ledger.specimen(facility, duplicateSkin).orElseThrow();
			assertFalse(useTool(ledger, player, facility, duplicateSkin));
			assertSame(duplicateBefore, ledger.specimen(facility, duplicateSkin).orElseThrow());
			assertEquals(1, ledger.facility(facility).orElseThrow().research(initialSkin.definition()).points());
			assertEquals(sanity + 10, player.getAttributeValue(LcAttributes.MAX_RATIONALITY), 0.001);
			assertEquals(spirit + 0.25, player.getAttributeValue(LcAttributes.SPIRIT_VULNERABLE), 0.001);
			var effect = player.getEffect(LcMobEffects.SKIN_PROPHECY);
			assertEquals(1200, effect.getDuration());
			effect.tickServer(level, player, () -> {});
			server.tick(1);
			assertTrue(useTool(ledger, player, facility, skin));
			assertEquals(1200, player.getEffect(LcMobEffects.SKIN_PROPHECY).getDuration());
			assertEquals(spirit + 0.25, player.getAttributeValue(LcAttributes.SPIRIT_VULNERABLE), 0.001);
			player.removeEffect(LcMobEffects.SKIN_PROPHECY);
			assertEquals(sanity, player.getAttributeValue(LcAttributes.MAX_RATIONALITY), 0.001);
			assertEquals(spirit, player.getAttributeValue(LcAttributes.SPIRIT_VULNERABLE), 0.001);

			double movement = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
			double attackSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);
			player.addEffect(new MobEffectInstance(LcMobEffects.BEHAVIOR_ADJUSTMENT, 2));
			assertEquals(movement * 1.15, player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.001);
			assertEquals(attackSpeed * 1.15, player.getAttributeValue(Attributes.ATTACK_SPEED), 0.001);
			player.removeEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT);
			assertEquals(movement, player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.001);
			assertEquals(attackSpeed, player.getAttributeValue(Attributes.ATTACK_SPEED), 0.001);
		}
	}

	@Test
	void portraitRejectsWithoutStaffAndConsumesTheNearestValidBondOnce() {
		var fixture = new Fixture(ToolBehavior.Mode.INSTANT, Effect.PORTRAIT_OF_ANOTHER_WORLD);
		fixture.run(() -> {
			when(fixture.level.getAllEntities()).thenReturn(List.of());
			var original = fixture.specimen();
			assertFalse(fixture.use());
			assertSame(original, fixture.specimen());
			assertEquals(0, fixture.researchPoints());
			var nearest = mockEmployee(fixture, 4);
			var farther = mockEmployee(fixture, 16);
			when(fixture.level.getAllEntities()).thenReturn(List.of(farther, nearest));
			var binding = new AtomicReference<Optional<PortraitBond>>();
			doAnswer(call -> {
				binding.set(call.getArgument(1));
				return null;
			}).when(fixture.player).setData(eq(LcAttachmentTypes.PORTRAIT_BOND), any());
			when(fixture.player.removeData(LcAttachmentTypes.PORTRAIT_BOND)).thenAnswer(call -> binding.getAndSet(null));
			assertTrue(fixture.use());
			var encoded = PortraitBond.CODEC.encodeStart(JsonOps.INSTANCE, binding.get().orElseThrow()).getOrThrow();
			binding.set(Optional.of(PortraitBond.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow()));
			assertSame(nearest, PortraitBond.consume(fixture.player, fixture.level, fixture.facility));
			assertSame(fixture.player, PortraitBond.consume(fixture.player, fixture.level, fixture.facility));
			assertFalse(fixture.tool.use(fixture.player, fixture.facility, fixture.id, original));
			fixture.time(11);
			assertTrue(fixture.use());
			when(nearest.isAlive()).thenReturn(false);
			assertSame(fixture.player, PortraitBond.consume(fixture.player, fixture.level, fixture.facility));
		});
	}

	@Test
	void faithReinforcesMeleeAndCrossbowWithoutReplacingTheirBaseModifiers() {
		var fixture = new Fixture(ToolBehavior.Mode.INSTANT, Effect.OLD_FAITH_AND_PROMISE);
		fixture.run(() -> {
			var random = mock(RandomSource.class);
			when(fixture.player.getRandom()).thenReturn(random);
			var stone = new ItemStack(Holder.direct(Items.STONE, DataComponentMap.EMPTY));
			when(fixture.player.getMainHandItem()).thenReturn(stone);
			assertFalse(fixture.use());
			assertEquals(0, fixture.specimen().behavior().version());
			assertEquals(0, fixture.researchPoints());
			var baseline = ItemAttributeModifiers.builder().add(LcAttributes.ATTACK_DAMAGE_MAIN_HAND,
					new AttributeModifier(Lobecorp.id("test_base_damage"), 7, AttributeModifier.Operation.ADD_VALUE),
					EquipmentSlotGroup.MAINHAND).build();
			var components = DataComponentMap.builder().set(DataComponents.ATTRIBUTE_MODIFIERS, baseline).build();
			for (var weapon : List.of(EgoWeaponItems.STANDARD_TRAINING_EGO.get(), EgoWeaponItems.SCREAMING_WEDGE.get())) {
				var stack = new ItemStack(Holder.direct(weapon, components));
				when(fixture.player.getMainHandItem()).thenReturn(stack);
				when(random.nextDouble()).thenReturn(0.8, 0.79, 0.64, 0.49);
				for (int level = 0; level <= 3; level++) {
					fixture.time(10 + fixture.specimen().behavior().version());
					assertTrue(fixture.use());
					assertEquals(level, stack.getOrDefault(LcDataComponents.EGO_REINFORCEMENT.get(), 0));
					assertEquals(1, stack.getCount());
				}
				assertTrue(stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().containsAll(baseline.modifiers()));
				assertTrue(stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
						.anyMatch(entry -> entry.attribute().equals(LcAttributes.ATTACK_DAMAGE_MAIN_HAND)
								&& entry.modifier().amount() == 3));
				fixture.time(10 + fixture.specimen().behavior().version());
				assertFalse(fixture.use());
			}
			assertEquals(0, InstantToolEffect.rollReinforcement(1, () -> 0.65));
			assertEquals(1, InstantToolEffect.rollReinforcement(2, () -> 0.5));
		});
	}

	@Test
	void clockPreservesFullChargeOnRefusalAndRewindsOnlyPendingMeltdownsAtItsFacility() {
		var fixture = new Fixture(ToolBehavior.Mode.INSTANT, Effect.BACKWARD_CLOCK);
		fixture.run(() -> {
			for (int charge = 1; charge <= 3; charge++) {
				fixture.time(10 + (charge - 1) * 200L);
				assertTrue(fixture.use());
				assertEquals(charge, fixture.specimen().behavior().charge());
				fixture.time(209 + (charge - 1) * 200L);
				assertFalse(fixture.use());
			}
			fixture.time(610);
			var full = fixture.specimen();
			assertFalse(fixture.use());
			assertSame(full, fixture.specimen());
			assertEquals(2, fixture.researchPoints());
			var other = UUID.randomUUID();
			fixture.ledger.createFacility(other, UUID.randomUUID());
			var expires = fixture.meltdown(fixture.facility, 610);
			var pending = fixture.meltdown(fixture.facility, 611);
			var foreign = fixture.meltdown(other, 900);
			var ordeal = UUID.randomUUID();
			assertTrue(fixture.ledger.markOrdealStarted(fixture.facility, ordeal));
			assertTrue(fixture.use());
			assertEquals(0, fixture.specimen().behavior().charge());
			assertEquals(0, fixture.ledger.specimen(fixture.facility, pending).orElseThrow().meltdownExpireGameTime());
			assertEquals(610, fixture.ledger.specimen(fixture.facility, expires).orElseThrow().meltdownExpireGameTime());
			assertEquals(900, fixture.ledger.specimen(other, foreign).orElseThrow().meltdownExpireGameTime());
			assertEquals(Optional.of(ordeal), fixture.ledger.facility(fixture.facility).orElseThrow().activeOrdealId());
			assertFalse(fixture.tool.use(fixture.player, fixture.facility, fixture.id, full));
		});
	}

	@Test
	void conversionDoesNotCreditDamageWithoutItsSettlementEventOrReplayTheSameTick() {
		var fixture = new Fixture(ToolBehavior.Mode.CHANNELLED, Effect.WE_CAN_CHANGE_ANYTHING);
		fixture.run(() -> {
			var damage = mock(DamageSource.class);
			try (var types = mockStatic(LcDamageTypes.class, withSettings().mockMaker(MockMakers.INLINE))) {
				types.when(() -> LcDamageTypes.source(fixture.level,
						LcDamageTypes.UNOWNED_WORK_RETALIATION.key(LcDamageType.PHYSICS), null, null)).thenReturn(damage);
				var hits = new AtomicInteger();
				when(fixture.player.hurtServer(fixture.level, damage, 2)).thenAnswer(call -> {
					hits.incrementAndGet();
					return true;
				});
				when(fixture.player.isAlive()).thenAnswer(call -> hits.get() < 3);
				assertTrue(fixture.use());
				fixture.time(49);
				ToolBehavior.tick(fixture.server, null);
				assertEquals(0, fixture.pendingEnergy());
				fixture.time(50);
				ToolBehavior.tick(fixture.server, null);
				ToolBehavior.tick(fixture.server, null);
				assertEquals(0, fixture.pendingEnergy());
				fixture.time(90);
				ToolBehavior.tick(fixture.server, null);
				assertEquals(0, fixture.pendingEnergy());
				fixture.time(130);
				ToolBehavior.tick(fixture.server, null);
				assertEquals(0, fixture.pendingEnergy());
				assertFalse(fixture.player.isAlive());
				verify(fixture.player, times(3)).hurtServer(fixture.level, damage, 2);
				assertEquals(0, fixture.researchPoints());
			}
		});
	}

	@Test
	void happinessGrantsOnlyTheAppropriateNativeEffectOnReturnOrTimeout() {
		var fixture = new Fixture(ToolBehavior.Mode.CHANNELLED, Effect.YOU_MUST_BE_HAPPY);
		fixture.run(() -> {
			assertTrue(fixture.use());
			fixture.time(11);
			assertTrue(fixture.use());
			assertEquals(1, fixture.researchPoints());
			assertTrue(fixture.use());
			fixture.time(131);
			ToolBehavior.tick(fixture.server, null);
			var effects = ArgumentCaptor.forClass(MobEffectInstance.class);
			verify(fixture.player, times(2)).addEffect(effects.capture(), isNull());
			assertEquals(LcMobEffects.MUST_BE_HAPPY, effects.getAllValues().getFirst().getEffect());
			assertEquals(1200, effects.getAllValues().getFirst().getDuration());
			assertEquals(LcMobEffects.HAPPINESS_EXHAUSTION, effects.getAllValues().getLast().getEffect());
			assertEquals(200, effects.getAllValues().getLast().getDuration());
			assertEquals(1, fixture.researchPoints());
			assertTrue(fixture.specimen().behavior().holder().isEmpty());
		});
	}

	@Test
	void researchNotesApplyWorkBonusesOnlyDuringTheLiveLease() {
		var fixture = new Fixture(ToolBehavior.Mode.BORROWED, Effect.RESEARCH_NOTES);
		fixture.run(() -> {
			assertEquals(0, WorkCurios.speed(fixture.player));
			assertTrue(fixture.use());
			assertEquals(10, WorkCurios.speed(fixture.player));
			assertEquals(10, WorkCurios.success(fixture.player, WorkType.INSTINCT, SPECIES));
			fixture.items.clear();
			ToolBehavior.tick(fixture.server, null);
			assertEquals(0, WorkCurios.speed(fixture.player));
			assertEquals(0, WorkCurios.success(fixture.player, WorkType.INSTINCT, SPECIES));
		});
	}

	@Test
	void behaviorAdjustmentDoesNotRefreshAfterReturnOrTokenRemoval() {
		var fixture = new Fixture(ToolBehavior.Mode.BORROWED, Effect.BEHAVIOR_ADJUSTMENT);
		fixture.run(() -> {
			assertTrue(fixture.use());
			fixture.time(11);
			ToolBehavior.tick(fixture.server, null);
			assertTrue(fixture.use());
			ToolBehavior.tick(fixture.server, null);
			assertTrue(fixture.use());
			fixture.items.clear();
			ToolBehavior.tick(fixture.server, null);
			var effects = ArgumentCaptor.forClass(MobEffectInstance.class);
			verify(fixture.player, times(3)).addEffect(effects.capture(), isNull());
			for (var effect : effects.getAllValues()) {
				assertEquals(LcMobEffects.BEHAVIOR_ADJUSTMENT, effect.getEffect());
				assertEquals(2, effect.getDuration());
			}
			assertTrue(fixture.specimen().behavior().holder().isEmpty());
			assertFalse(EntityStateTags.has(fixture.player, TAG));
			verify(fixture.player, times(2)).removeEffect(LcMobEffects.BEHAVIOR_ADJUSTMENT);
		});
	}

	private static UUID addTool(FacilitySavedData ledger, UUID facility, String name) {
		var species = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id(name));
		var specimen = UUID.randomUUID();
		assertTrue(ledger.addSpecimen(facility, specimen, new SpecimenData(species, SpecimenState.CONTAINED, 0, 1,
				Optional.empty(), Optional.empty(), Optional.empty(), 0, 0, 0, 0)));
		return specimen;
	}

	private static boolean useTool(FacilitySavedData ledger, ServerPlayer player, UUID facility, UUID id) {
		var specimen = ledger.specimen(facility, id).orElseThrow();
		return ledger.definition(specimen).orElseThrow().toolBehavior().orElseThrow().use(player, facility, id, specimen);
	}

	private static FacilityEmployee mockEmployee(Fixture fixture, double distance) {
		var employee = mock(FacilityEmployee.class, withSettings().mockMaker(MockMakers.INLINE));
		var id = UUID.randomUUID();
		when(employee.getUUID()).thenReturn(id);
		when(employee.isAlive()).thenReturn(true);
		when(employee.blockPosition()).thenReturn(BlockPos.ZERO);
		when(employee.serves(fixture.facility, fixture.player.getUUID())).thenReturn(true);
		when(fixture.player.distanceToSqr(employee)).thenReturn(distance);
		when(fixture.level.getEntity(id)).thenReturn(employee);
		return employee;
	}

	@Test
	void instantAndChannelledSettleOnceAndReleaseTheirLeases() {
		var instant = new Fixture(ToolBehavior.Mode.INSTANT);
		instant.run(() -> {
			assertTrue(instant.use());
			assertFalse(instant.use());
			assertEquals(List.of(0L), instant.rewards);
		});
		var channel = new Fixture(ToolBehavior.Mode.CHANNELLED);
		channel.run(() -> {
			assertTrue(channel.use());
			assertFalse(channel.use());
			assertTrue(EntityStateTags.has(channel.player, TAG));
			channel.time(12);
			assertTrue(channel.use());
			assertFalse(EntityStateTags.has(channel.player, TAG));
			assertEquals(List.of(2L), channel.rewards);
			assertTrue(channel.use());
			when(channel.core.containsInterior(channel.level, BlockPos.ZERO)).thenReturn(false);
			ToolBehavior.tick(channel.server, null);
			assertFalse(EntityStateTags.has(channel.player, TAG));
			assertTrue(channel.specimen().behavior().holder().isEmpty());
			when(channel.core.containsInterior(channel.level, BlockPos.ZERO)).thenReturn(true);
			assertTrue(channel.use());
			channel.time(32);
			ToolBehavior.tick(channel.server, null);
			assertFalse(EntityStateTags.has(channel.player, TAG));
			assertTrue(channel.specimen().behavior().holder().isEmpty());
			assertEquals(List.of(2L), channel.rewards);
		});
	}

	@Test
	void borrowedCopiesCannotSettleTwiceAndDepartureClosesTheLease() {
		var fixture = new Fixture(ToolBehavior.Mode.BORROWED);
		fixture.run(() -> {
			assertTrue(fixture.use());
			fixture.items.add(fixture.items.getFirst().copy());
			fixture.time(12);
			assertTrue(fixture.use());
			assertTrue(fixture.items.stream().allMatch(ItemStack::isEmpty));
			assertEquals(List.of(2L), fixture.rewards);
			assertFalse(EntityStateTags.has(fixture.player, TAG));

			assertTrue(fixture.use());
			ToolBehavior.clear(fixture.server);
			assertFalse(EntityStateTags.has(fixture.player, TAG));
			ToolBehavior.tick(fixture.server, null);
			assertTrue(EntityStateTags.has(fixture.player, TAG));
			ToolBehavior.tick(fixture.server, fixture.player.getUUID());
			assertTrue(fixture.specimen().behavior().holder().isEmpty());
			assertFalse(EntityStateTags.has(fixture.player, TAG));
			assertEquals(List.of(2L), fixture.rewards);

			assertTrue(fixture.use());
			when(fixture.players.getPlayer(fixture.player.getUUID())).thenReturn(null);
			ToolBehavior.tick(fixture.server, null);
			assertTrue(fixture.specimen().behavior().holder().isEmpty());
			assertFalse(EntityStateTags.has(fixture.player, TAG));
			when(fixture.players.getPlayer(fixture.player.getUUID())).thenReturn(fixture.player);
			assertTrue(fixture.use());
			fixture.items.clear();
			ToolBehavior.tick(fixture.server, null);
			assertTrue(fixture.specimen().behavior().holder().isEmpty());
			assertFalse(EntityStateTags.has(fixture.player, TAG));

			assertTrue(fixture.use());
			when(fixture.player.isAlive()).thenReturn(false);
			ToolBehavior.tick(fixture.server, null);
			assertTrue(fixture.specimen().behavior().holder().isEmpty());
			assertFalse(EntityStateTags.has(fixture.player, TAG));
			assertEquals(List.of(2L), fixture.rewards);
		});
	}

	private static final class Fixture {
		private final UUID facility = UUID.randomUUID();
		private final UUID id = UUID.randomUUID();
		private final ServerLevel level = mock(ServerLevel.class);
		private final PlayerList players = mock(PlayerList.class);
		private final MinecraftServer server = mock(MinecraftServer.class, withSettings().mockMaker(MockMakers.INLINE)
				.defaultAnswer(call -> switch (call.getMethod().getName()) {
					case "overworld" -> level;
					case "getPlayerList" -> players;
					default -> RETURNS_DEFAULTS.answer(call);
				}));
		private final ServerPlayer player = mock(ServerPlayer.class);
		private final ContainmentCoreBlockEntity core = mock(ContainmentCoreBlockEntity.class);
		private final List<Long> rewards = new ArrayList<>();
		private final List<ItemStack> items = new ArrayList<>();
		private final FacilitySavedData ledger;
		private final ToolBehavior tool;

		private Fixture(ToolBehavior.Mode mode) {
			this(mode, Effect.NONE);
		}

		private Fixture(ToolBehavior.Mode mode, Effect effect) {
			var tag = effect == Effect.RESEARCH_NOTES ? ToolBehavior.RESEARCH_NOTES_TAG : TAG;
			int duration = switch (effect) {
				case NONE -> 20;
				case WE_CAN_CHANGE_ANYTHING -> 160;
				default -> 120;
			};
			tool = new ToolBehavior(mode, duration, tag, new AbnormalityTrait() {
				@Override
				public void onInteract(Context context) {
					rewards.add(context.elapsedTicks());
				}
			}, effect);
			var definition = new AbnormalityDefinition(Optional.empty(), DangerLevel.TETH,
					new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 10, 2, Map.of(), List.of(), false,
					Map.of(), Optional.empty(), 1, false, List.of(), Optional.of(tool));
			ledger = new FacilitySavedData(key -> definition) {};
			var worker = UUID.randomUUID();
			when(players.getPlayer(worker)).thenReturn(player);
			when(player.getUUID()).thenReturn(worker);
			when(player.level()).thenReturn(level);
			when(player.isAlive()).thenReturn(true);
			when(player.getMainHandItem()).thenReturn(ItemStack.EMPTY);
			when(player.blockPosition()).thenReturn(BlockPos.ZERO);
			when(level.getServer()).thenReturn(server);
			when(level.dimension()).thenReturn(Level.OVERWORLD);
			when(level.isLoaded(BlockPos.ZERO)).thenReturn(true);
			when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(core);
			when(core.containsInterior(level, BlockPos.ZERO)).thenReturn(true);
			var inventory = mock(Inventory.class);
			when(player.getInventory()).thenReturn(inventory);
			when(inventory.getFreeSlot()).thenReturn(0);
			when(inventory.getContainerSize()).thenAnswer(ignored -> items.size());
			when(inventory.getItem(anyInt())).thenAnswer(call -> items.get(call.getArgument(0)));
			when(inventory.add(any(ItemStack.class))).thenAnswer(call -> items.add(call.getArgument(0)));
			var attachment = new EntityStateAttachment();
			when(player.getData(LcAttachmentTypes.ENTITY_STATES)).thenReturn(attachment);
			when(player.getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES)).thenReturn(attachment);
			ledger.createFacility(facility, worker);
			ledger.beginShift(facility, 10, 0, 20);
			ledger.addSpecimen(facility, id, new SpecimenData(SPECIES, SpecimenState.CONTAINED, 2, 1,
					Optional.of(POSITION), Optional.empty(), Optional.empty(), 0, 0, 0, 0));
			time(10);
		}

		private void run(Runnable test) {
			try (var savedData = mockStatic(FacilitySavedData.class, withSettings().mockMaker(MockMakers.INLINE)
					     .defaultAnswer(call -> call.getMethod().getName().equals("get")
							     ? RETURNS_DEFAULTS.answer(call) : call.callRealMethod()));
			     var borrowed = mockStatic(BorrowedAbnormalityToolItem.class, withSettings().mockMaker(MockMakers.INLINE))) {
				savedData.when(() -> FacilitySavedData.get(server)).thenReturn(ledger);
				borrowed.when(() -> BorrowedAbnormalityToolItem.create(any(BorrowedToolData.class)))
						.thenAnswer(call -> tokenStack(call.getArgument(0, BorrowedToolData.class)));
				test.run();
			} finally {
				ToolBehavior.clear(server);
			}
		}

		private static ItemStack tokenStack(BorrowedToolData token) {
			var removed = new AtomicBoolean();
			return mock(ItemStack.class, withSettings().mockMaker(MockMakers.INLINE)
					.defaultAnswer(call -> switch (call.getMethod().getName()) {
						case "copy" -> tokenStack(token);
						case "get" -> !removed.get() && call.getArgument(0) == LcDataComponents.BORROWED_ABNORMALITY_TOOL.get()
								? token : null;
						case "isEmpty" -> removed.get();
						case "shrink" -> {
							removed.set(true);
							yield null;
						}
						default -> RETURNS_DEFAULTS.answer(call);
					}));
		}

		private boolean use() {
			return tool.use(player, facility, id, specimen());
		}

		private SpecimenData specimen() {
			return ledger.specimen(facility, id).orElseThrow();
		}

		private void time(long ticks) {
			when(level.getGameTime()).thenReturn(ticks);
		}

		private long researchPoints() {
			return ledger.facility(facility).orElseThrow().research(SPECIES).points();
		}

		private long pendingEnergy() {
			return ledger.facility(facility).orElseThrow().pendingShiftEnergy();
		}

		private UUID meltdown(UUID owner, long deadline) {
			var id = UUID.randomUUID();
			assertTrue(ledger.addSpecimen(owner, id, new SpecimenData(SPECIES, SpecimenState.CONTAINED, 2, 1,
					Optional.of(POSITION), Optional.empty(), Optional.empty(), 0, 0, 0, 0).withMeltdown(deadline)));
			return id;
		}
	}
}
