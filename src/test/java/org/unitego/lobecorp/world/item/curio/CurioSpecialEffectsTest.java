package org.unitego.lobecorp.world.item.curio;

import org.unitego.egocurios.GiftItems.Gift;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.events.LivingEntityEvents;
import org.unitego.lobecorp.integration.CurioFixture;
import org.unitego.lobecorp.integration.HeadlessTestServer;
import org.unitego.egocurios.GiftEffects;
import org.unitego.egocurios.HarmonySpeed;
import org.unitego.egocurios.HealingTimers;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;
import top.theillusivec4.curios.api.SlotContext;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("headless-game")
class CurioSpecialEffectsTest {
	@Test
	void galaxyRequiresOneHundredInjuredTicksPerWearerSlotAndStack(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var wearer = server.createPlayer("GalaxyWearer");
			var otherWearer = server.createPlayer("GalaxyOther");
			var item = EgoCuriosItems.OUR_GALAXY.get();
			var slot = slot(item.slot(), wearer, 0);
			var secondSlot = slot(item.slot(), wearer, 1);
			var otherSlot = slot(item.slot(), otherWearer, 0);
			var stack = new ItemStack(item);
			var secondStack = new ItemStack(item);
			var otherStack = new ItemStack(item);

			wearer.setHealth(wearer.getMaxHealth());
			tick(item, slot, stack, 150);
			wearer.setHealth(10);
			otherWearer.setHealth(10);
			tick(item, slot, stack, 99);
			tick(item, secondSlot, secondStack, 1);
			tick(item, otherSlot, otherStack, 1);
			assertEquals(10, wearer.getHealth());
			assertEquals(10, otherWearer.getHealth());
			tick(item, slot, stack, 1);
			assertEquals(11, wearer.getHealth());

			tick(item, secondSlot, secondStack, 98);
			assertEquals(11, wearer.getHealth());
			tick(item, secondSlot, secondStack, 1);
			assertEquals(12, wearer.getHealth());
			tick(item, otherSlot, otherStack, 98);
			assertEquals(10, otherWearer.getHealth());
			tick(item, otherSlot, otherStack, 1);
			assertEquals(11, otherWearer.getHealth());

			tick(item, slot, stack, 99);
			item.onUnequip(secondSlot, ItemStack.EMPTY, secondStack.copy());
			item.onUnequip(slot, ItemStack.EMPTY, stack.copy());
			assertNull(wearer.getExistingDataOrNull(HealingTimers.HEALING));
			assertNotNull(otherWearer.getExistingDataOrNull(HealingTimers.HEALING));
			tick(item, slot, stack, 1);
			assertEquals(12, wearer.getHealth());
			tick(item, slot, stack, 98);
			assertEquals(12, wearer.getHealth());
			tick(item, slot, stack, 1);
			assertEquals(13, wearer.getHealth());
			tick(item, slot, stack, 99);
			tick(item, slot, new ItemStack(item), 1);
			assertEquals(13, wearer.getHealth());
		}
	}

	@Test
	void harmonyRefundsAndRefreshesOnlySourcedSpiritLoss(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var wearer = server.createPlayer("HarmonyWearer");
			server.loadTickingChunk(BlockPos.ZERO);
			var item = EgoCuriosItems.HARMONY.get();
			CurioFixture.equip(wearer, item, true);
			var level = server.overworld();
			var speed = wearer.getAttribute(Attributes.ATTACK_SPEED);
			double baseline = speed.getValue();
			float initial = LcDamageUtil.getMaxRationality(wearer);
			LcDamageUtil.setRationality(wearer, initial - 2);
			assertEquals(initial - 2, LcDamageUtil.getRationality(wearer));
			assertNull(wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));
			assertEquals(baseline, speed.getValue(), 0.00001);

			var source = level.damageSources().playerAttack(wearer);
			long now = level.getGameTime();
			LcDamageUtil.applySpiritDamage(wearer, source, 5);
			assertEquals(initial - 6, LcDamageUtil.getRationality(wearer));
			assertEquals(now + 60, wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));
			assertEquals(baseline + 0.10, speed.getValue(), 0.00001);
			EgoCurioUtil.refreshEquipment(wearer);
			assertEquals(baseline + 0.10, speed.getValue(), 0.00001);

			server.tick(5);
			LcDamageUtil.applySpiritDamage(wearer, source, 5);
			long expires = level.getGameTime() + 60;
			assertEquals(expires, wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));
			var context = slot(item.slot(), wearer, 0);
			var stack = EgoCurioUtil.equipped(wearer).getFirst();
			server.tick(59);
			item.curioTick(context, stack);
			assertEquals(baseline + 0.10, speed.getValue(), 0.00001);
			server.tick(1);
			item.curioTick(context, stack);
			assertEquals(baseline, speed.getValue(), 0.00001);
			assertNull(wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));

			LcDamageUtil.applySpiritDamage(wearer, source, 5);
			assertEquals(baseline + 0.10, speed.getValue(), 0.00001);
			item.onUnequip(context, ItemStack.EMPTY, stack);
			assertEquals(baseline, speed.getValue(), 0.00001);
			assertNull(wearer.getExistingDataOrNull(HarmonySpeed.HARMONY_UNTIL));
		}
	}

	@Test
	void understandingEyeBoostsEachMainHandWeaponOnceIncludingNativeCopies(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var wearer = server.createPlayer("EyeWearer");
			CurioFixture.equip(wearer, EgoCuriosItems.COMPREHENSION_EYE.get(), true);
			for (var weapon : List.of(EgoWeaponItems.COMPREHENSION_TETH.get(), EgoWeaponItems.COMPREHENSION_HE.get())) {
				var main = new ItemStack(weapon);
				var offhand = new ItemStack(weapon);
				wearer.setItemInHand(InteractionHand.MAIN_HAND, main);
				wearer.setItemInHand(InteractionHand.OFF_HAND, offhand);
				assertEquals(105, EgoCurioUtil.weaponDamage(wearer, main, 100), 0.0001);
				assertEquals(105, EgoCurioUtil.weaponDamage(wearer, main.copy(), 100), 0.0001);
				assertEquals(100, EgoCurioUtil.weaponDamage(wearer, offhand, 100));
				var other = new ItemStack(EgoWeaponItems.SANGUINE_DESIRE.get());
				wearer.setItemInHand(InteractionHand.MAIN_HAND, other);
				assertEquals(100, EgoCurioUtil.weaponDamage(wearer, other, 100));
				assertEquals(100, EgoCurioUtil.weaponDamage(wearer, offhand, 100));
			}
		}
	}

	@Test
	void understandingBackUsesSingleVersionLoreAndAnAttackInputErosionHit(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var level = server.overworld();
			server.loadTickingChunk(BlockPos.ZERO);
			var wearer = server.createPlayer("BackWearer");
			level.addNewPlayer(wearer);
			wearer.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8);
			var item = EgoCuriosItems.COMPREHENSION_BACK.get();
			var stack = new ItemStack(item);
			var lore = stack.get(DataComponents.LORE);
			assertNotNull(lore);
			var description = (TranslatableContents) lore.lines().getFirst().getContents();
			assertEquals("item.ego_curios.comprehension_back_curios.description.0", description.getKey());
			try (var stream = getClass().getResourceAsStream("/assets/lobecorp/lang/en_us.json")) {
				assertNotNull(stream);
				var lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
				assertEquals("Attacking can trigger one tentacle for 25% of attack damage as Erosion.",
						lang.get(description.getKey()).getAsString());
				assertFalse(lang.has("item.ego_curios.comprehension_back_curios.pending.version"));
			}

			var context = slot(EgoCurioSlots.LEFT_BACK, wearer, 0);
			item.curioTick(context, stack);
			assertNull(HitboxManager.get(level, 1));
			ComprehensionBack.onAttackInput(wearer);
			var hitbox = HitboxManager.get(level, 1);
			assertNotNull(hitbox);
			assertNull(HitboxManager.get(level, 2));
			var target = mock(LivingEntity.class);
			when(target.hurtServer(same(level), any(DamageSource.class), anyFloat())).thenAnswer(call -> {
				var source = call.<DamageSource>getArgument(1);
				assertTrue(source.is(LcDamageTypes.PLAYER_SKILL_EROSION));
				assertEquals(2.0F, call.<Float>getArgument(2).floatValue());
				return true;
			});
			assertTrue(hitbox.template().effect().apply(new HitboxEffectContext(level, hitbox, wearer, target, Vec3.ZERO)));
			item.onUnequip(context, ItemStack.EMPTY, stack);
		}
	}

	@Test
	void discordOnlyRollsForEligibleDamagePortions(@TempDir Path world) throws Exception {
		try (var server = HeadlessTestServer.start(world)) {
			var random = mock(RandomSource.class);
			when(random.nextFloat()).thenReturn(0.079F, 0.08F, 0.079F, 0.079F);
			var wearer = server.createPlayer("DiscordWearer", random);
			CurioFixture.equip(wearer, EgoCuriosItems.DISCORD.get(), true);
			float max = LcDamageUtil.getMaxRationality(wearer);
			LcDamageUtil.setRationality(wearer, -max + 4);
			clearInvocations(random);
			assertEquals(4, EgoCurioUtil.resourceDamage(wearer, LcDamageType.SPIRIT, 4));
			assertEquals(5, EgoCurioUtil.resourceDamage(wearer, LcDamageType.SPIRIT, 5));
			verify(random, never()).nextFloat();
			assertEquals(0, EgoCurioUtil.resourceDamage(wearer, LcDamageType.SPIRIT, 3));
			assertEquals(3, EgoCurioUtil.resourceDamage(wearer, LcDamageType.SPIRIT, 3));
			LcDamageUtil.setRationality(wearer, -max);
			assertTrue(ResourceBreakUtil.state(wearer).panicBroken());
			LcDamageUtil.setRationality(wearer, -max + 4);
			clearInvocations(random);
			assertEquals(3, EgoCurioUtil.resourceDamage(wearer, LcDamageType.SPIRIT, 3));
			verify(random, never()).nextFloat();
			LcDamageUtil.setRationality(wearer, 0);
			assertFalse(ResourceBreakUtil.state(wearer).panicBroken());
			LcDamageUtil.setTheSoul(wearer, 5);
			assertEquals(5, EgoCurioUtil.resourceDamage(wearer, LcDamageType.THE_SOUL, 5));
			assertEquals(0, EgoCurioUtil.resourceDamage(wearer, LcDamageType.THE_SOUL, 4));
			wearer.setHealth(10);
			assertFalse(GiftEffects.avoidsHealthDamage(wearer, 10));
			assertTrue(GiftEffects.avoidsHealthDamage(wearer, 9));
			clearInvocations(random);
			var source = LcDamageTypes.source(server.overworld(), LcDamageTypes.SOUL_COMPENSATION, wearer, wearer);
			var event = new LivingDamageEvent.Pre(wearer, new DamageContainer(source, 9));
			LivingEntityEvents.onLivingDamage(event);
			assertEquals(9, event.getNewDamage());
			verify(random, never()).nextFloat();
		}
	}

	private static SlotContext slot(String name, LivingEntity wearer, int index) {
		return new SlotContext(EgoCurioSlots.identifier(name), wearer, index, false, true);
	}

	private static void tick(Gift item, SlotContext slot, ItemStack stack, int ticks) {
		for (int elapsed = 0; elapsed < ticks; elapsed++) {
			item.curioTick(slot, stack);
		}
	}
}
