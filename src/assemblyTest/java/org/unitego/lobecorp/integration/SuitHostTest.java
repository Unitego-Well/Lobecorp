package org.unitego.lobecorp.integration;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.registry.world.item.LcItems;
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
	void primarySuitSlotAppliesOneSetAndRestoresBaseAttributes() throws Exception {
		try (var server = HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_SUIT_WORLD")))) {
			var catalyst = new ItemStack(LcItems.HE_CATALYST.get());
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
					assertEquals(suit.item().get().spec().multiplier(type), resistance.get(type), 1e-6);
				}
			} finally {
				stacks.setStackInSlot(0, ItemStack.EMPTY);
				NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(wearer));
			}
			assertFalse(EgoArmorItems.MIMICRY_SUIT.matches(wearer));
			assertFalse(QueryActiveSuitEvent.matches(wearer, EgoArmorItems.MIMICRY_SUIT.item().getId()));
			assertEquals(0, wearer.getArmorValue());
			assertEquals(before, LcDamageContext.effectiveResistance(wearer));
		}
	}
}
