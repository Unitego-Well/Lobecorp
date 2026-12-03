package org.unitego.lobecorp.world.containment;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.entity.state.EntityStateAttachment;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.item.component.BorrowedToolData;
import org.unitego.lobecorp.world.item.tool.BorrowedAbnormalityToolItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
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
		var behavior = new SpecimenBehaviorState(Optional.of(UUID.randomUUID()), 7, 25);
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
			tool = new ToolBehavior(mode, 20, TAG, new AbnormalityTrait() {
				@Override
				public void onInteract(Context context) {
					rewards.add(context.elapsedTicks());
				}
			});
			var definition = new AbnormalityDefinition(Optional.empty(), DangerLevel.TETH,
					new AbnormalityDefinition.WorkPreferences(0, 0, 0, 0), 10, 2, Map.of(), List.of(), false,
					Map.of(), Optional.empty(), 1, false, List.of(), Optional.of(tool));
			ledger = new FacilitySavedData(key -> definition) {};
			var worker = UUID.randomUUID();
			when(players.getPlayer(worker)).thenReturn(player);
			when(player.getUUID()).thenReturn(worker);
			when(player.level()).thenReturn(level);
			when(player.isAlive()).thenReturn(true);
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
			try (var savedData = mockStatic(FacilitySavedData.class, withSettings().mockMaker(MockMakers.INLINE));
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
	}
}
