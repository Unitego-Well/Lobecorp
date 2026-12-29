package org.unitego.lobecorp.integration;

import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.component.CustomData;
import org.unitego.seedoflight.api.virtue.VirtueRequirements;
import org.unitego.seedoflight.api.combat.EquipmentComponents;
import org.unitego.seedoflight.api.containment.FacilityService;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.egoequipment.SuitCatalog;
import org.unitego.egoequipment.WeaponCatalog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.entity.EntityType;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.egocurios.HarmonySpeed;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.DangerRating;
import org.unitego.seedoflight.api.combat.ResourceDamageEvent.Resource;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;
import org.unitego.seedoflight.api.combat.QueryActiveSuitEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@Tag("headless-game")
@EnabledIfEnvironmentVariable(named = "LOBE_SUIT_WORLD", matches = ".+")
class SuitHostTest {
	@Test
	@Timeout(180)
	void containmentCoreKeepsItsOwnerAndUnitAfterWorldReload() throws Exception {
		var world = Path.of(System.getenv("LOBE_SUIT_WORLD"));
		var id = Identifier.parse("containment:containment_core");
		var block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
		var type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id).orElseThrow();
		BlockPos pos;
		java.util.UUID owner;
		java.util.UUID unit;
		try (var server = HeadlessTestServer.startExisting(world)) {
			var level = server.overworld();
			var supervisor = server.createDamageablePlayer("CoreOwner");
			owner = supervisor.getUUID();
			pos = new BlockPos(supervisor.getBlockX(), level.getMaxY() - 8, supervisor.getBlockZ());
			server.loadTickingChunk(pos);
			assertTrue(level.isEmptyBlock(pos));
			var state = block.defaultBlockState();
			assertTrue(level.setBlock(pos, state, Block.UPDATE_ALL));
			block.setPlacedBy(level, pos, state, supervisor, new ItemStack(block));
			var core = level.getBlockEntity(pos);
			assertNotNull(core);
			assertSame(type, core.getType());
			var tag = core.saveWithoutMetadata(level.registryAccess());
			assertEquals(owner, tag.read("supervisor", UUIDUtil.CODEC).orElseThrow());
			unit = tag.read("unit", UUIDUtil.CODEC).orElseThrow();
			assertTrue(FacilityService.find(server).isPresent());
			assertTrue(server.saveEverything(true, true, true));
		}
		try (var server = HeadlessTestServer.startExisting(world)) {
			server.loadTickingChunk(pos);
			var level = server.overworld();
			var core = level.getBlockEntity(pos);
			assertNotNull(core);
			assertSame(type, core.getType());
			var tag = core.saveWithoutMetadata(level.registryAccess());
			assertEquals(owner, tag.read("supervisor", UUIDUtil.CODEC).orElseThrow());
			assertEquals(unit, tag.read("unit", UUIDUtil.CODEC).orElseThrow());
			assertTrue(level.removeBlock(pos, false));
			assertNull(level.getBlockEntity(pos));
		}
	}

	@Test
	@Timeout(180)
	void primarySuitSlotAppliesOneSetAndRestoresBaseAttributes() throws Exception {
		try (var server = HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_SUIT_WORLD")))) {
			verifyCatalogEggs();
			verifyEquipment();
			checkCatalysts();
			var catalyst = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("containment:awakening_catalyst_he")));
			assertEquals(DangerRating.Grade.HE, DangerRating.get(catalyst).orElseThrow());
			var wearer = server.createDamageablePlayer("SuitTester");
			float mind = LcDamageUtil.getMaxRationality(wearer);
			assertTrue(mind > 0);
			LcDamageUtil.setRationality(wearer, mind / 2);
			assertEquals(mind / 2, CombatResources.balance(wearer, Resource.SPIRIT));
			CombatResources.restore(wearer, Resource.SPIRIT, mind / 2);
			assertEquals(mind, LcDamageUtil.getRationality(wearer));
			var inventory = CuriosApi.getCuriosInventory(wearer).orElseThrow();
			var slot = EgoCurioSlots.SUIT_IDENTIFIER;
			if (inventory.getStacksHandler(slot).isEmpty()) {
				inventory.loadDatapacks();
			}
			var stacks = inventory.getStacksHandler(slot).orElseThrow().getStacks();
			assertEquals(1, stacks.getSlots());
			assertTrue(stacks.getStackInSlot(0).isEmpty());
			var before = LcDamageContext.effectiveResistance(wearer);
			try {
				var suit = EgoArmorItems.MIMICRY_SUIT;
				var stack = new ItemStack(suit.item().get());
				assertTrue(stacks.isItemValid(0, stack));
				stacks.setStackInSlot(0, stack);
				NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
				NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
				assertTrue(suit.matches(wearer));
				assertTrue(QueryActiveSuitEvent.matches(wearer, suit.item().getId()));
				assertFalse(EgoArmorItems.PENITENCE_SUIT.matches(wearer));
				assertEquals(22, wearer.getArmorValue());
				assertEquals(12, wearer.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
				assertEquals(0.3, wearer.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1e-6);
				var resistance = LcDamageContext.effectiveResistance(wearer);
				for (var type : LcDamageType.values()) {
					assertEquals(suit.spec().multiplier(type), resistance.get(type), 1e-6);
				}
			} finally {
				stacks.setStackInSlot(0, ItemStack.EMPTY);
				NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
			}
			assertFalse(EgoArmorItems.MIMICRY_SUIT.matches(wearer));
			assertFalse(QueryActiveSuitEvent.matches(wearer, EgoArmorItems.MIMICRY_SUIT.item().getId()));
			assertEquals(0, wearer.getArmorValue());
			assertEquals(before, LcDamageContext.effectiveResistance(wearer));
			verifyNoise(wearer);
			verifyGiftLoss(wearer);
		}
	}

	private static void checkCatalysts() {
		for (var grade : DangerRating.Grade.values()) {
			var name = grade.getSerializedName();
			var key = Identifier.parse("containment:awakening_catalyst_" + name);
			var stack = new ItemStack(BuiltInRegistries.ITEM.getOptional(key).orElseThrow());
			assertEquals(name, stack.get(EquipmentComponents.DANGER_LEVEL.get()), key.toString());
			assertEquals(grade, DangerRating.get(stack).orElseThrow(), key.toString());
		}
	}

	private static void verifyEquipment() {
		assertEquals(WeaponCatalog.values().length, EgoWeaponItems.BUILDERS.size());
		for (var holder : EgoWeaponItems.BUILDERS.keySet()) {
			var stack = holder.get().getDefaultInstance();
			assertEquals(holder.getId().getPath(), WeaponCatalog.find(stack).orElseThrow().path());
			assertSame(holder.get(), IEgoWeapon.require(holder.get()).asItem());
			assertNotNull(stack.get(LcDataComponents.ITEM_SKILLS));
			assertNotNull(IEgoWeapon.require(holder.get()).attackDefinition());
		}
		assertEquals(63, EgoArmorItems.SUITS.size());
		for (var suit : EgoArmorItems.SUITS.values()) {
			var stack = suit.item().get().getDefaultInstance();
			assertSame(suit, EgoArmorItems.suit(stack));
			assertEquals(suit.item().getId().getPath(), SuitCatalog.find(stack).orElseThrow().name() + "_suit");
		}
	}

	private static void verifyCatalogEggs() {
		assertEquals(83, AbnormalitieEntityTypes.CATALOG_STAND_INS.size());
		AbnormalitieEntityTypes.CATALOG_STAND_INS.forEach((name, type) -> verifyEgg(name, type.get()));
		verifyEgg("training_rabbits", AbnormalitieEntityTypes.TRAINING_RABBITS.get());
		verifyEgg("the_queen_of_hatred", AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get());
	}

	private static void verifyEgg(String name, EntityType<?> type) {
		var egg = CatalogTypes.egg(name).get();
		assertSame(egg, SpawnEggItem.byId(type).orElseThrow().value(), name);
		assertSame(type, SpawnEggItem.getType(egg.getDefaultInstance()), name);
	}

	private static void verifyNoise(ServerPlayer wearer) {
		var handler = CuriosApi.getCuriosInventory(wearer).orElseThrow()
				.getStacksHandler(EgoCurioSlots.SUIT_IDENTIFIER).orElseThrow();
		var stacks = handler.getStacks();
		var gift = EgoCuriosItems.NOISE.get();
		var suit = new ItemStack(EgoArmorItems.NOISE_SUIT.item().get());
		CurioFixture.equip(wearer, gift, true);
		try {
			NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
			float mind = LcDamageUtil.getMaxRationality(wearer);
			double speed = wearer.getAttributeValue(Attributes.ATTACK_SPEED);
			stacks.setStackInSlot(0, suit);
			checkNoise(wearer, mind - 10, speed + 0.1);
			handler.getActiveStates().set(0, false);
			checkNoise(wearer, mind, speed);
			handler.getActiveStates().set(0, true);
			checkNoise(wearer, mind - 10, speed + 0.1);
			var requirement = VirtueRequirements.fromLegacy(9999, 0, 0, 0, 0);
			var encoded = VirtueRequirements.CODEC.encodeStart(NbtOps.INSTANCE, requirement).getOrThrow();
			stacks.getStackInSlot(0).set(EquipmentComponents.REQUIREMENTS.get(), CustomData.of(encoded.asCompound().orElseThrow()));
			checkNoise(wearer, mind, speed);
			stacks.getStackInSlot(0).remove(EquipmentComponents.REQUIREMENTS.get());
			checkNoise(wearer, mind - 10, speed + 0.1);
			stacks.setStackInSlot(0, ItemStack.EMPTY);
			checkNoise(wearer, mind, speed);
		} finally {
			handler.getActiveStates().set(0, true);
			stacks.setStackInSlot(0, ItemStack.EMPTY);
			CurioFixture.equip(wearer, gift, false);
		}
	}

	private static void checkNoise(ServerPlayer wearer, float mind, double speed) {
		NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
		NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
		assertEquals(mind, LcDamageUtil.getMaxRationality(wearer));
		assertEquals(speed, wearer.getAttributeValue(Attributes.ATTACK_SPEED), 1e-6);
	}

	private static void verifyGiftLoss(ServerPlayer wearer) {
		var gift = EgoCuriosItems.HARMONY.get();
		CurioFixture.equip(wearer, gift, true);
		float maximum = LcDamageUtil.getMaxRationality(wearer);
		double speed = wearer.getAttributeValue(Attributes.ATTACK_SPEED);
		try {
			LcDamageUtil.setRationality(wearer, maximum - 2);
			assertEquals(maximum - 2, LcDamageUtil.getRationality(wearer));
			assertNull(wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));
			var level = wearer.level();
			LcDamageUtil.applySpiritDamage(wearer, level.damageSources().playerAttack(wearer), 5);
			assertEquals(maximum - 6, LcDamageUtil.getRationality(wearer));
			assertEquals(level.getGameTime() + 60, wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));
			assertEquals(speed + 0.1, wearer.getAttributeValue(Attributes.ATTACK_SPEED), 1e-6);
		} finally {
			CurioFixture.equip(wearer, gift, false);
			LcDamageUtil.setRationality(wearer, maximum);
		}
	}
}
