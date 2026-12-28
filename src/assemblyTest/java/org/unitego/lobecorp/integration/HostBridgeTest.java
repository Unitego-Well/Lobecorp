package org.unitego.lobecorp.integration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.containment.conductor.ConductorData;
import org.unitego.containment.conductor.ConductorOrders;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.conductor.world.ConductorView;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.seedoflight.api.combat.CombatAttributes;
import org.unitego.seedoflight.api.combat.CombatShields;
import org.unitego.seedoflight.api.combat.PanicTypes;
import org.unitego.seedoflight.api.combat.ResourceBreaks;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@Tag("headless-game")
@Timeout(180)
@EnabledIfEnvironmentVariable(named = "LOBE_MARCH_WORLD", matches = ".+")
class HostBridgeTest {
	private static HeadlessTestServer start() throws Exception {
		return HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_MARCH_WORLD")));
	}

	@Test
	void vanillaOrdersExpireOnRelease() throws Exception {
		try (var server = start()) {
			var level = server.overworld();
			server.loadTickingChunk(new BlockPos(8, 180, 8));
			var roster = ConductorData.get(server);
			roster.putTeam("integration");
			var skeleton = spawn(level, EntityType.WITHER_SKELETON);
			var bow = new ItemStack(Items.BOW);
			assertFalse(skeleton.canHoldItem(bow));
			assertTrue(roster.join(skeleton, "integration"));
			assertTrue(skeleton.canHoldItem(bow));
			roster.remove(skeleton.getUUID());
			assertFalse(skeleton.canHoldItem(bow));

			var breeze = spawn(level, EntityType.BREEZE);
			var target = spawn(level, EntityType.ZOMBIE);
			assertFalse(breeze.canAttack(target));
			assertTrue(roster.join(breeze, "integration"));
			assertTrue(roster.update(breeze, unit -> unit.command(ConductorData.OrderType.ATTACK, target.getUUID(), target.position())));
			assertTrue(ConductorOrders.isCommandedTarget(breeze, target));
			assertTrue(breeze.canAttack(target));
			roster.remove(breeze.getUUID());
			assertFalse(breeze.canAttack(target));

			var dragon = spawn(level, EntityType.ENDER_DRAGON);
			var phase = new DragonHoldingPatternPhase(dragon);
			var destination = new Vec3(45, 190, 30);
			assertTrue(roster.join(dragon, "integration"));
			assertTrue(roster.update(dragon, unit -> unit.command(ConductorData.OrderType.MOVE, null, destination)));
			assertEquals(destination, phase.getFlyTargetLocation());
			phase.doServerTick(level);
			roster.remove(dragon.getUUID());
			assertNull(phase.getFlyTargetLocation());
			dragon.discard();
			target.discard();
			breeze.discard();
			skeleton.discard();
		}
	}

	private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type) {
		var mob = Objects.requireNonNull(type.create(level, EntitySpawnReason.COMMAND));
		mob.setPos(8, 180, 8);
		assertTrue(level.addFreshEntity(mob));
		return mob;
	}

	@Test
	void remoteTrackingCloses() throws Exception {
		try (var server = start()) {
			var player = server.createDamageablePlayer("View");
			var level = server.overworld();
			level.addNewPlayer(player);
			var eye = player.position().add(32, 8, 0);
			ConductorView.update(player, true, eye);
			ConductorView.tick(server);
			server.tick(2);
			assertEquals(eye, ConductorView.position(player));
			assertTrue(ConductorView.observes(player, eye));
			ConductorView.update(player, false, eye);
			assertNull(ConductorView.position(player));
			assertFalse(ConductorView.observes(player, eye));
		}
	}

	@Test
	void incomingIsScaledExactlyOnce() throws Exception {
		try (var server = start()) {
			var target = server.createDamageablePlayer("Receiver");
			var actor = server.createDamageablePlayer("Origin");
			Objects.requireNonNull(target.getAttribute(CombatAttributes.DAMAGE_TAKEN)).setBaseValue(1.5);
			ResourceBreaks.setPanicType(actor, PanicTypes.ATROPHIED);
			LcDamageUtil.setRationality(actor, -1);
			float outgoing = ResourceBreaks.outgoing(actor);
			assertNotEquals(1F, outgoing);
			var expected = 10 * 1.5F * outgoing;
			assertEquals(expected, post(target, actor.damageSources().playerAttack(actor)).getAmount(), 0.001);
			for (var color : LcDamageType.values()) {
				var source = actor.damageSources().playerAttack(actor);
				source.lobecorp$addLcDamageType(color);
				var event = post(target, source);
				assertEquals(expected, event.getAmount(), 0.001, color.name());
				assertTrue(CombatShields.resolved(event));
				assertSame(color, Objects.requireNonNull(LcDamageUtil.context(event.getContainer())).color());
			}
			var bypass = actor.damageSources().playerAttack(actor);
			bypassArmor(bypass);
			var vanilla = post(target, bypass);
			assertNull(LcDamageUtil.context(vanilla.getContainer()));
			assertEquals(expected, vanilla.getAmount(), 0.001);
			var resolved = new LivingIncomingDamageEvent(target, new DamageContainer(bypass, 10));
			CombatShields.setResolved(resolved, 7);
			NeoForge.EVENT_BUS.post(resolved);
			assertEquals(7, resolved.getAmount());
			assertNull(LcDamageUtil.context(resolved.getContainer()));
			var compensation = LcDamageTypes.source(server.overworld(), LcDamageTypes.SOUL_COMPENSATION, actor, actor);
			assertEquals(10, post(target, compensation).getAmount());
		}
	}

	@Test
	void overflowPreservesDirectAndCausingEntitiesOnce() throws Exception {
		try (var server = start()) {
			var level = server.overworld();
			server.loadTickingChunk(new BlockPos(8, 180, 8));
			var target = spawn(level, EntityType.VILLAGER);
			var actor = server.createDamageablePlayer("SoulOrigin");
			var arrow = Objects.requireNonNull(EntityType.ARROW.create(level, EntitySpawnReason.COMMAND));
			var source = new DamageSource(level.damageSources().generic().typeHolder(), arrow, actor);
			source.lobecorp$setLcDamageType(LcDamageType.THE_SOUL);
			Objects.requireNonNull(target.getAttribute(CombatAttributes.MAX_SOUL)).setBaseValue(20);
			Objects.requireNonNull(target.getAttribute(CombatAttributes.SOUL)).setBaseValue(1);
			LcDamageUtil.setTheSoul(target, 1);
			var events = new ArrayList<LivingDamageEvent.Post>();
			Consumer<LivingDamageEvent.Post> observer = event -> {
				if (event.getEntity() == target) {
					events.add(event);
				}
			};
			NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, observer);
			try {
				assertTrue(target.hurtServer(level, source, 3));
				assertEquals(2, events.size());
				assertSame(source, events.getFirst().getSource());
				var compensation = events.getLast().getSource();
				assertTrue(compensation.is(LcDamageTypes.SOUL_COMPENSATION));
				assertSame(arrow, compensation.getDirectEntity());
				assertSame(actor, compensation.getEntity());
				assertEquals(0, LcDamageUtil.getTheSoul(target));
				assertEquals(target.getMaxHealth() / 10, events.getLast().getHealthDamage(), 0.001);
			} finally {
				NeoForge.EVENT_BUS.unregister(observer);
				target.discard();
			}
		}
	}

	@Test
	void bypassWeaponStillChecksPermissionAndRecolors() throws Exception {
		try (var server = start()) {
			var actor = server.createDamageablePlayer("Sword");
			actor.setGameMode(GameType.CREATIVE);
			var target = server.createDamageablePlayer("Shield");
			var stack = new ItemStack(BuiltInRegistries.ITEM.getOptional(
					Identifier.parse("ego_equipment:mimicry_weapon")).orElseThrow());
			actor.setItemSlot(EquipmentSlot.MAINHAND, stack);
			stack.remove(LcDataComponents.VIRTUE_REQUIREMENTS);
			assertTrue(post(target, weaponSource(actor)).isCanceled());
			stack.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.none());
			var event = post(target, weaponSource(actor));
			assertFalse(event.isCanceled());
			assertNotNull(LcDamageType.resolveExplicit(event.getSource()));
			assertNotNull(LcDamageUtil.context(event.getContainer()));
		}
	}

	private static void bypassArmor(DamageSource source) {
		source.lobecorp$add(DamageTypeTags.BYPASSES_ARMOR);
		source.lobecorp$remove(Tags.DamageTypes.IS_PHYSICAL);
		for (var color : LcDamageType.values()) {
			source.lobecorp$removeLcDamageType(color);
		}
		assertNull(LcDamageType.resolve(source));
	}

	private static DamageSource weaponSource(ServerPlayer actor) {
		var source = actor.damageSources().playerAttack(actor);
		bypassArmor(source);
		assertNull(LcDamageType.resolve(source));
		assertTrue(EgoWeaponEventUtil.isNativeCandidate(source));
		return source;
	}

	private static LivingIncomingDamageEvent post(ServerPlayer target, DamageSource source) {
		return NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(target, new DamageContainer(source, 10)));
	}
}
