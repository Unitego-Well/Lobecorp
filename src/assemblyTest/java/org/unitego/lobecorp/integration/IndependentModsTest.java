package org.unitego.lobecorp.integration;

import org.unitego.seedoflight.api.combat.Remains;
import org.unitego.lobecorp.util.animation.LcAnimationDebugUtil;
import java.util.Set;
import java.util.EnumSet;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.work.WorkCurios;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockMakers;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.LcLevels;
import org.unitego.lobecorp.registry.world.item.WarpItems;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.world.item.SpawnEggItems;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.seedoflight.api.combat.CombatAttachments;
import org.unitego.seedoflight.api.combat.DangerRating;
import org.unitego.seedoflight.api.combat.DangerRating.Grade;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.seedoflight.api.combat.CombatAttributes;
import org.unitego.egocurios.GiftItems;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.seedoflight.api.combat.EquipmentComponents;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.seedoflight.api.combat.CombatParticipant;
import org.unitego.seedoflight.api.containment.FacilityService;
import org.unitego.seedoflight.api.containment.GatherAbnormalitiesEvent;
import org.unitego.seedoflight.api.containment.GatherBlueprintsEvent;
import org.unitego.seedoflight.api.containment.GatherToolProgramsEvent;
import org.unitego.seedoflight.api.containment.GatherWorkProgramsEvent;
import org.unitego.seedoflight.api.containment.GatherWorkRewardsEvent;
import org.unitego.seedoflight.api.containment.WorkReward;
import org.unitego.seedoflight.api.debug.DevelopmentLog;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IndependentModsTest {

	@Test
	void allCatalogTypesAndEggsUseTheModuleFactory() {
		assertSame(CatalogTypes.ENTITIES, AbnormalitieEntityTypes.REGISTER);
		assertEquals(88, CatalogTypes.ENTITIES.getEntries().size());
		for (var type : CatalogTypes.ENTITIES.getEntries()) {
			assertEquals("ego_abnormalities", type.getId().getNamespace());
			assertSame(type.get(), BuiltInRegistries.ENTITY_TYPE.getValue(type.getId()));
			assertFalse(BuiltInRegistries.ENTITY_TYPE.containsKey(Lobecorp.id(type.getId().getPath())));
		}
		for (var egg : List.of(SpawnEggItems.THE_QUEEN_OF_HATRED, SpawnEggItems.TRAINING_RABBITS)) {
			assertEquals("ego_abnormalities", egg.getId().getNamespace());
			assertSame(egg.get(), BuiltInRegistries.ITEM.getValue(egg.getId()));
			assertFalse(BuiltInRegistries.ITEM.containsKey(Lobecorp.id(egg.getId().getPath())));
		}
		assertEquals(83, SpawnEggItems.CATALOG_ABNORMALITIES.size());
		assertSame(CatalogTypes.egg("the_queen_of_hatred"), SpawnEggItems.THE_QUEEN_OF_HATRED);
		assertSame(CatalogTypes.egg("training_rabbits"), SpawnEggItems.TRAINING_RABBITS);
		SpawnEggItems.CATALOG_ABNORMALITIES.forEach((id, egg) -> {
			assertSame(CatalogTypes.egg(id), egg);
			assertFalse(BuiltInRegistries.ITEM.containsKey(Lobecorp.id(id + "_spawn_egg")));
			assertEquals("ego_abnormalities", egg.getId().getNamespace());
			var type = AbnormalitieEntityTypes.CATALOG_STAND_INS.get(id).get();
			assertSame(type, BuiltInRegistries.ENTITY_TYPE.getValue(AbnormalitieEntityTypes.CATALOG_STAND_INS.get(id).getId()));
			assertSame(egg.get(), BuiltInRegistries.ITEM.getValue(egg.getId()));
		});
	}

	@Test
	void onlyTheHostOwnsTheBackstreetsDestinationAndFixedAnchor() {
		assertEquals(Lobecorp.id("city/backstreets/midnight_cleanup"), LcLevels.MIDNIGHT_CLEANUP.identifier());
		var path = "warp_anchor_backstreets_midnight";
		assertSame(WarpItems.WARP_ANCHOR_BACKSTREETS_MIDNIGHT.get(), BuiltInRegistries.ITEM.getValue(Lobecorp.id(path)));
		for (var namespace : List.of("containment", "ego_equipment", "ego_abnormalities", "ego_curios", "seed_of_light")) {
			assertFalse(BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath(namespace, path)));
		}
		assertSame(org.unitego.containment.WarpItems.anchorItem(), WarpItems.WARP_ANCHOR);
	}

	@Test
	void integratedGiftsShareTheModuleRegistryAndKeepTheirComponents() {
		assertSame(GiftItems.ITEMS, EgoCuriosItems.REGISTER);
		assertEquals(72, GiftItems.ITEMS.getEntries().size());
		for (var gift : GiftItems.ITEMS.getEntries()) {
			assertEquals("ego_curios", gift.getId().getNamespace());
			assertSame(gift.get(), BuiltInRegistries.ITEM.getValue(gift.getId()));
			assertInstanceOf(EgoCurioItem.class, gift.get());
			assertFalse(BuiltInRegistries.ITEM.containsKey(Lobecorp.id(gift.getId().getPath())));
		}
		assertFalse(assertInstanceOf(EgoCurioItem.class, EgoCuriosItems.HARMONY.get()).functionalComponents().isEmpty());
	}

	@Test
	void depletionRegistriesBelongToSeedOfLight() {
		for (var path : List.of("panic_type", "soul_type")) {
			assertTrue(BuiltInRegistries.REGISTRY.containsKey(Identifier.fromNamespaceAndPath("seed_of_light", path)));
			assertFalse(BuiltInRegistries.REGISTRY.containsKey(Lobecorp.id(path)));
		}
	}

	@Test
	void dangerAndCombatMemoryAreSharedAcrossTheAssembly() {
		assertSame(CombatAttachments.COMBAT_MEMORY, LcAttachmentTypes.COMBAT_MEMORY);
		assertSame(EquipmentComponents.DANGER_LEVEL, LcDataComponents.DANGER_LEVEL);
		assertEquals("seed_of_light", CombatAttachments.DANGER_LEVEL.getId().getNamespace());
		assertEquals(Grade.WAW, DangerRating.get(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get()).orElseThrow());
		var catalyst = new ItemStack(Holder.direct(BuiltInRegistries.ITEM.getValue(Identifier.parse("containment:awakening_catalyst_he")), DataComponentMap.EMPTY));
		DangerLevelUtil.set(catalyst, DangerLevel.HE);
		assertEquals(Grade.HE, DangerRating.get(catalyst).orElseThrow());
		DangerLevelUtil.clear(catalyst);
		assertTrue(DangerRating.get(catalyst).isEmpty());
	}

	@Test
	void queenEffectsAndParticlesBelongToAbnormalities() {
		for (var path : List.of("queen_laser", "queen_channel_laser", "queen_magic_circle", "queen_convergent")) {
			assertTrue(BuiltInRegistries.PARTICLE_TYPE.containsKey(Identifier.fromNamespaceAndPath("ego_abnormalities", path)));
			assertFalse(BuiltInRegistries.PARTICLE_TYPE.containsKey(Lobecorp.id(path)));
		}
		for (var path : List.of("hatred_mark", "queen_damage_reduction")) {
			assertTrue(BuiltInRegistries.MOB_EFFECT.containsKey(Identifier.fromNamespaceAndPath("ego_abnormalities", path)));
			assertFalse(BuiltInRegistries.MOB_EFFECT.containsKey(Lobecorp.id(path)));
		}
	}

	@Test
	void weaponIdentityAndReinforcementHaveOneProvider() {
		assertSame(EquipmentComponents.SOURCE, LcDataComponents.WEAPON_SOURCE_ID);
		assertSame(EquipmentComponents.REINFORCEMENT, LcDataComponents.EGO_REINFORCEMENT);
		for (var component : List.of(EquipmentComponents.SOURCE, EquipmentComponents.REINFORCEMENT)) {
			var id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.get());
			assertNotNull(id);
			assertEquals("seed_of_light", id.getNamespace());
			assertFalse(BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(Lobecorp.id(id.getPath())));
		}
	}

	@Test
	void animationDiagnosticUsesSharedState() {
		var previous = EnumSet.noneOf(DevelopmentLog.class);
		for (var log : DevelopmentLog.values()) {
			if (log.enabled()) {
				previous.add(log);
			}
		}
		try {
			DevelopmentLog.configure(Set.of(DevelopmentLog.ANIMATION));
			assertTrue(LcAnimationDebugUtil.isEnabled());
			assertFalse(DevelopmentLog.SKILL.enabled());
			DevelopmentLog.ANIMATION.setEnabled(false);
			assertFalse(LcAnimationDebugUtil.isEnabled());
		} finally {
			DevelopmentLog.configure(previous);
		}
	}

	@Test
	void integratedCombatUsesTheSeedContractForExternalParticipantsAndDefense() {
		var bridge = assertInstanceOf(IndependentMods.class, ModContributions.active());
		assertTrue(bridge.muzzleVelocities(new Vec3(0, 1, 0), RandomSource.create(571)).size() >= 10);
		assertEquals(5, bridge.mitigate(4, 2, 3));
		assertEquals(-2, bridge.mitigate(4, -0.5, 3));
		assertEquals(0, bridge.mitigate(4, 0, -3));
		var actor = mock(LivingEntity.class, withSettings().extraInterfaces(CombatParticipant.class));
		var target = mock(LivingEntity.class);
		when(((CombatParticipant) actor).isNaturalCombatAlly(target)).thenReturn(true);
		assertTrue(CombatUtil.isAllied(actor, target));
		assertFalse(CombatUtil.canHarm(actor, target));
	}

	@Test
	void integratedHordeCommandsUseTheIndependentRouteRules() {
		var bridge = assertInstanceOf(IndependentMods.class, ModContributions.active());
		assertEquals(List.of(new Vec3(1, 2, 3)), bridge.waypoints("1,2,3"));
		assertThrows(IllegalArgumentException.class, () -> bridge.waypoints("NaN,2,3"));
		assertFalse(bridge.withinCorridor(new Vec3(-1, 0, 0), 0, Vec3.ZERO, new Vec3(1, 0, 0), 0, 10, 3));
		assertEquals(1.0487, bridge.groundSpeed(0.69F, 0.6F), 0.001);
		assertEquals(0, bridge.marchDistance(-10, 0.25, 30));
		assertEquals(12.5, bridge.marchDistance(50, 0.25, 30));
		assertEquals(30, bridge.marchDistance(200, 0.25, 30));
	}

	@Test
	void integratedRemainsWakeUpWhenTheyStartMoving() {
		var body = mock(LivingEntity.class);
		body.tickCount = 2;
		when(body.isAlive()).thenReturn(true);
		when(body.getDeltaMovement()).thenReturn(new Vec3(0.2, 0, 0));
		assertFalse(Remains.resting(body));
	}

	@Test
	void registrationsAreAvailableWithoutStartingAWorld() {
		for (var name : List.of("skin_prophecy", "must_be_happy", "happiness_exhaustion", "behavior_adjustment")) {
			assertTrue(BuiltInRegistries.MOB_EFFECT.containsKey(Identifier.fromNamespaceAndPath("containment", name)), name);
			assertFalse(BuiltInRegistries.MOB_EFFECT.containsKey(Lobecorp.id(name)), name);
		}
		assertTrue(ModList.get().isLoaded("seed_of_light"));
		for (var id : List.of("ego_abnormalities", "ego_curios", "ego_equipment", "containment")) {
			assertTrue(ModList.get().isLoaded(id), id);
		}
		assertInstanceOf(IndependentMods.class, ModContributions.active());
		assertEquals(85, GatherAbnormalitiesEvent.collect().size());
		assertEquals(68, NeoForge.EVENT_BUS.post(new GatherWorkProgramsEvent()).defaults().size());
		var tools = NeoForge.EVENT_BUS.post(new GatherToolProgramsEvent());
		assertEquals(17, tools.defaults().size());
		assertEquals(9, tools.effects().size());
		assertTrue(tools.effects().keySet().stream().allMatch(id -> id.getNamespace().equals("containment")));
		var rewards = NeoForge.EVENT_BUS.post(new GatherWorkRewardsEvent()).defaults();
		assertEquals(66, rewards.size());
		if (!rewards.isEmpty()) {
			var magic = rewards.get(CatalogTypes.id("der_freischutz"));
			assertEquals(0.05, magic.chance());
			assertEquals(0.5, magic.minimumPositiveRatio());
			assertEquals(EgoCuriosItems.MAGIC_BULLET.getId(), magic.rewards().getFirst().item());
		}
		var blueprints = NeoForge.EVENT_BUS.post(new GatherBlueprintsEvent()).defaults();
		assertEquals(129, blueprints.size());
		if (!blueprints.isEmpty()) assertEquals(48, blueprints.get(EgoWeaponItems.MAGIC_BULLET.getId()).energy());
	}

	@Test
	void combatAttributesHaveOnlyOneOwner() {
		assertSame(CombatAttributes.MAX_RATIONALITY, LcAttributes.MAX_RATIONALITY);
		assertSame(CombatAttributes.ATTACK_SPEED_OFF_HAND, LcAttributes.ATTACK_SPEED_OFF_HAND);
		var owned = BuiltInRegistries.ATTRIBUTE.keySet().stream()
				.filter(id -> id.getNamespace().equals("seed_of_light")).toList();
		assertEquals(29, owned.size());
		for (var id : owned) {
			assertFalse(BuiltInRegistries.ATTRIBUTE.containsKey(Lobecorp.id(id.getPath())));
		}
	}

	@Test
	void containmentProvidesTheFacilityService() {
		assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("containment:facility_employee")));
		assertFalse(BuiltInRegistries.ENTITY_TYPE.containsKey(Lobecorp.id("facility_employee")));
		var core = Identifier.parse("containment:containment_core");
		assertTrue(BuiltInRegistries.BLOCK.containsKey(core));
		assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(core));
		assertFalse(BuiltInRegistries.BLOCK.containsKey(Lobecorp.id("containment_core")));
		assertFalse(BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(Lobecorp.id("containment_core")));
		var server = mock(MinecraftServer.class, withSettings().mockMaker(MockMakers.INLINE));
		doReturn(true).when(server).isSameThread();
		assertTrue(FacilityService.find(server).isPresent());
	}

	@Test
	void javaAndDataPackRulesUseTheSameContract() {
		var json = JsonParser.parseString("""
				{"abnormality":"external:creature","chance":1,"rewards":[{"item":"external:gift","weight":4}]}
				""");
		var rule = WorkReward.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		var event = new GatherWorkRewardsEvent();
		event.register(rule.species(), rule);
		assertEquals(rule, event.defaults().get(rule.species()));
		assertThrows(IllegalArgumentException.class, () -> event.register(rule.species(), rule));
		assertThrows(IllegalArgumentException.class, () -> new WorkReward(rule.species(), Optional.empty(),
				0, Double.NaN, rule.rewards()));
	}

	@Test
	void giftsApplyWorkHealingAndWeaponBonusesOnce() {
		var wearer = mock(LivingEntity.class);
		var level = mock(ServerLevel.class);
		when(wearer.level()).thenReturn(level);
		var inventory = mock(ICuriosItemHandler.class);
		var weapon = new ItemStack(Holder.direct(EgoWeaponItems.GREEN_STEM.get(), DataComponentMap.EMPTY));
		var gifts = List.of(EgoCuriosItems.GREEN_STEM, EgoCuriosItems.MIMICRY, EgoCuriosItems.BEAR_PAWS,
				EgoCuriosItems.GRINDER_MK4).stream()
				.map(gift -> new ItemStack(Holder.direct(gift.get(), DataComponentMap.EMPTY))).toList();
		try (var api = mockStatic(CuriosApi.class, withSettings().mockMaker(MockMakers.INLINE))) {
			api.when(() -> CuriosApi.getCuriosInventory(wearer)).thenReturn(Optional.of(inventory));
			when(inventory.isEquipped(ArgumentMatchers.<Predicate<ItemStack>>any())).thenAnswer(call -> {
				Predicate<ItemStack> predicate = call.getArgument(0);
				return gifts.stream().anyMatch(predicate);
			});
			assertEquals(13, WorkCurios.success(wearer, WorkType.INSIGHT, AbnormalityCatalogEntries.HAPPY_TEDDY_BEAR));
			assertEquals(0, WorkCurios.speed(wearer));
			assertEquals(21, NeoForge.EVENT_BUS.post(new LivingHealEvent(wearer, 20)).getAmount());
			assertEquals(15, EgoCurioUtil.weaponDamage(wearer, weapon, 10));
		}
	}

	@Test
	void magicBulletRequiresEquippedCurioAndAppliesOnce() {
		var wearer = mock(LivingEntity.class);
		var inventory = mock(ICuriosItemHandler.class);
		var charm = assertInstanceOf(EgoCurioItem.class, EgoCuriosItems.MAGIC_BULLET.get());
		var weapon = new ItemStack(Holder.direct(EgoWeaponItems.MAGIC_BULLET.get(), DataComponentMap.EMPTY));
		var other = new ItemStack(Holder.direct(EgoWeaponItems.PINK.get(), DataComponentMap.EMPTY));
		try (var api = mockStatic(CuriosApi.class, withSettings().mockMaker(MockMakers.INLINE))) {
			api.when(() -> CuriosApi.getCuriosInventory(wearer)).thenReturn(Optional.of(inventory));
			assertEquals(10, EgoCurioUtil.weaponDamage(wearer, weapon, 10));
			when(inventory.isEquipped(charm)).thenReturn(true);
			var equipped = new ItemStack(Holder.direct(charm, DataComponentMap.EMPTY));
			when(inventory.isEquipped(ArgumentMatchers.<Predicate<ItemStack>>any())).thenAnswer(call -> {
				Predicate<ItemStack> predicate = call.getArgument(0);
				return predicate.test(equipped);
			});
			assertEquals(10, EgoCurioUtil.weaponDamage(wearer, other, 10));
			assertTrue(charm.functionalComponents().isEmpty());
			assertEquals(13, EgoCurioUtil.weaponDamage(wearer, weapon, 10));
		}
	}
}
