package org.unitego.lobecorp.integration;

import org.unitego.seedoflight.api.combat.ResourceBreaks;
import java.util.UUID;
import org.unitego.containment.Employee;
import org.unitego.seedoflight.api.containment.GatherToolProgramsEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CrossbowItem;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import com.google.common.util.concurrent.Uninterruptibles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.containment.LcAbnormalities;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;
import org.unitego.seedoflight.api.combat.SoulTypes;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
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
		var input = CraftingInput.of(2, 2, List.of(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("containment:echo_shard"))), new ItemStack(Items.PAPER),
				ItemStack.EMPTY, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("containment:echo_shard")))));
		var recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
		assertEquals(Identifier.parse("containment:anomaly_trace_carrier"), recipe.id().identifier());
		var product = recipe.value().assemble(input);
		assertTrue(product.is(BuiltInRegistries.ITEM.getValue(Identifier.parse("containment:anomaly_trace_carrier"))));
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
			ResourceBreaks.setSoulType(target, SoulTypes.FINAL_CURTAIN);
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
				assertEquals(18, target.getMaxHealth(), 0.001);
				assertEquals(target.getMaxHealth() / 10, events.getLast().getHealthDamage(), 0.001);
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
	void reinforcementIncreasesActualMeleeAndCrossbowHitDamage() {
		var level = server.overworld();
		var random = mock(RandomSource.class);
		when(random.nextDouble()).thenReturn(0D);
		var player = server.createPlayer("Reinforcer", random);
		var base = new BlockPos(120, -59, 8);
		var faith = NeoForge.EVENT_BUS.post(new GatherToolProgramsEvent()).effects()
				.get(Identifier.parse("containment:old_faith_and_promise")).effect();
		var context = new GatherToolProgramsEvent.Context(player, UUID.randomUUID(), player, GatherToolProgramsEvent.Phase.START, 0);
		var field = base.offset(0, 0, 16);
		server.loadTickingChunk(field);
		var shooter = assertInstanceOf(Employee.class, BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("containment:facility_employee")).create(level, EntitySpawnReason.COMMAND));
		shooter.setNoAi(true);
		shooter.setPos(field.getX() + 0.5, field.getY(), field.getZ() + 0.5);
		assertTrue(level.addFreshEntity(shooter));
		try {
			var melee = new ItemStack(EgoWeaponItems.STANDARD_TRAINING_EGO.get());
			shooter.setItemSlot(EquipmentSlot.MAINHAND, melee.copy());
			server.tick(1);
			var plainMelee = meleeDamage(shooter, field);
			player.setItemSlot(EquipmentSlot.MAINHAND, melee);
			assertTrue(faith.apply(context));
			assertEquals(1, melee.get(LcDataComponents.EGO_REINFORCEMENT.get()));
			shooter.setItemSlot(EquipmentSlot.MAINHAND, melee.copy());
			server.tick(1);
			assertTrue(meleeDamage(shooter, field) > plainMelee);

			var crossbow = new ItemStack(EgoWeaponItems.SCREAMING_WEDGE.get());
			var plainArrow = arrowDamage(shooter, field, crossbow.copy());
			player.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
			assertTrue(faith.apply(context));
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

	private static StandInAbnormalityEntity standIn(String id, int offset) {
		var key = ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Identifier.fromNamespaceAndPath("ego_abnormalities", id));
		return standIn(key, offset);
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
