package org.unitego.lobecorp.integration;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockMakers;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.block.LcBlocks;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.util.debug.LcDebugUtil;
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
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IndependentModsTest {
	private static final List<String> ENABLED = List.of(System.getProperty("lobecorp.test.contentMods").split(","));

	@Test
	void assemblyCommandChangesOnlyTheSelectedSharedDiagnostic() {
		assertNotNull(ModContributions.active());
		var previous = LcDebugUtil.snapshot();
		try {
			LcDebugUtil.setAllEnabled(false);
			LcDebugUtil.setEnabled(LcDebugUtil.Category.ANIMATION, true);
			assertEquals(LcDebugUtil.isEnabled(LcDebugUtil.Category.ANIMATION), DevelopmentLog.ANIMATION.enabled());
			assertFalse(DevelopmentLog.SKILL.enabled());
		} finally {
			LcDebugUtil.setAllEnabled(false);
			for (var category : previous) {
				LcDebugUtil.setEnabled(category, true);
			}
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
		var bridge = ModContributions.active();
		var body = mock(LivingEntity.class);
		body.tickCount = 2;
		when(body.isAlive()).thenReturn(true);
		when(body.getDeltaMovement()).thenReturn(new Vec3(0.2, 0, 0));
		assertFalse(bridge.restingRemains(body));
	}

	@Test
	void registrationsAreAvailableWithoutStartingAWorld() {
		assertTrue(ModList.get().isLoaded("seed_of_light"));
		Map.of("EGO-Abnormalities", "ego_abnormalities", "EGO-Curios", "ego_curios",
				"EGO-Equipment", "ego_equipment", "Containment", "containment").forEach((project, id) ->
				assertEquals(ENABLED.contains(project), ModList.get().isLoaded(id), id));
		assertInstanceOf(IndependentMods.class, ModContributions.active());
		boolean catalog = ENABLED.contains("EGO-Abnormalities");
		assertEquals(catalog ? 85 : 0, GatherAbnormalitiesEvent.collect().size());
		assertEquals(catalog ? 68 : 0, NeoForge.EVENT_BUS.post(new GatherWorkProgramsEvent()).defaults().size());
		var tools = NeoForge.EVENT_BUS.post(new GatherToolProgramsEvent());
		assertEquals(catalog ? 17 : 0, tools.defaults().size());
		assertTrue(tools.effects().isEmpty());
		var rewards = NeoForge.EVENT_BUS.post(new GatherWorkRewardsEvent()).defaults();
		assertEquals(catalog && ENABLED.contains("EGO-Curios") ? 66 : 0, rewards.size());
		if (!rewards.isEmpty()) {
			var magic = rewards.get(Lobecorp.id("der_freischutz"));
			assertEquals(0.05, magic.chance());
			assertEquals(0.5, magic.minimumPositiveRatio());
			assertEquals(EgoCuriosItems.MAGIC_BULLET.getId(), magic.rewards().getFirst().item());
		}
		var blueprints = NeoForge.EVENT_BUS.post(new GatherBlueprintsEvent()).defaults();
		assertEquals(catalog && ENABLED.contains("EGO-Equipment") ? 129 : 0, blueprints.size());
		if (!blueprints.isEmpty()) assertEquals(48, blueprints.get(EgoWeaponItems.MAGIC_BULLET.getId()).energy());
	}

	@Test
	void legacyHostRemainsTheOnlyFacilityOwner() {
		assertSame(LcEntityTypes.FACILITY_EMPLOYEE.get(), BuiltInRegistries.ENTITY_TYPE.getOptional(Lobecorp.id("facility_employee")).orElseThrow());
		assertSame(LcBlocks.CONTAINMENT_CORE.get(), BuiltInRegistries.BLOCK.getOptional(Lobecorp.id("containment_core")).orElseThrow());
		var server = mock(MinecraftServer.class, withSettings().mockMaker(MockMakers.INLINE));
		doReturn(true).when(server).isSameThread();
		assertTrue(FacilityService.find(server).isEmpty());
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
	void magicBulletRequiresEquippedCurioAndDoesNotStackWithLegacyDamage() {
		var wearer = mock(LivingEntity.class);
		var inventory = mock(ICuriosItemHandler.class);
		var charm = EgoCuriosItems.MAGIC_BULLET.get();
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
			float base = 10;
			for (var component : charm.functionalComponents()) base = component.weaponDamage(wearer, weapon, base);
			assertEquals(10, base);
			boolean paired = ENABLED.contains("EGO-Curios") && ENABLED.contains("EGO-Equipment");
			assertEquals(paired ? 13 : 10, EgoCurioUtil.weaponDamage(wearer, weapon, base));
		}
	}
}
