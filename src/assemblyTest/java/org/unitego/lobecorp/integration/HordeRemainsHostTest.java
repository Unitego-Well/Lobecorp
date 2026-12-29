package org.unitego.lobecorp.integration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.util.horde.HordeCleanupUtil;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeRules;
import org.unitego.lobecorp.world.horde.HordeSavedData;
import org.unitego.lobecorp.world.horde.HordeTargetAssignment;
import org.unitego.seedoflight.api.combat.Remains;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@Tag("headless-game")
@EnabledIfEnvironmentVariable(named = "LOBE_MARCH_WORLD", matches = ".+")
class HordeRemainsHostTest {
	@Test
	@Timeout(180)
	void rejectedExternalMemberSurvivesReopenAndGetsOneBody() throws Exception {
		var world = Path.of(System.getenv("LOBE_MARCH_WORLD"));
		var pos = new BlockPos(8, 240, 8);
		var attempts = new ArrayList<Remains>();
		Consumer<EntityJoinLevelEvent> reject = event -> {
			if (event.getEntity() instanceof Remains remains && HordeParticipant.isEvent(remains)) {
				attempts.add(remains);
				event.setCanceled(true);
			}
		};
		Death death;
		NeoForge.EVENT_BUS.addListener(reject);
		try (var server = HeadlessTestServer.startExisting(world); var ignored = loadSite(server, pos)) {
			death = kill(server, pos);
			server.tick(23);
			assertTrue(attempts.size() >= 2);
			assertTrue(attempts.stream().allMatch(body -> body.cleanupAt() == death.deadline()));
			assertNotNull(server.overworld().getEntity(death.member()));
			assertTrue(server.saveEverything(true, true, true));
		} finally {
			NeoForge.EVENT_BUS.unregister(reject);
		}
		try (var server = HeadlessTestServer.startExisting(world); var ignored = loadSite(server, pos)) {
			var level = server.overworld();
			server.tick(5);
			var bodies = level.getEntitiesOfClass(Remains.class, new net.minecraft.world.phys.AABB(pos).inflate(16),
					body -> HordeParticipant.get(body).equals(death.participant()));
			assertEquals(1, bodies.size());
			var body = bodies.getFirst();
			assertEquals(death.deadline(), body.cleanupAt());
			assertEquals(death.member(), body.snapshot().read("UUID", UUIDUtil.CODEC).orElseThrow());
			assertEquals(death.life(), body.snapshot().getLongOr("MarchLife", -1));
			assertNull(level.getEntity(death.member()));
			body.expireAt(death.deadline() - 1);
			body.expireAt(death.deadline());
			assertEquals(death.deadline() - 1, body.cleanupAt());
			body.discard();
		}
	}

	private static AutoCloseable loadSite(HeadlessTestServer server, BlockPos pos) {
		var chunk = ChunkPos.containing(pos);
		var level = server.overworld();
		boolean forced = level.setChunkForced(chunk.x(), chunk.z(), true);
		try {
			server.loadTickingChunk(pos);
		} catch (RuntimeException | Error failure) {
			if (forced) {
				level.setChunkForced(chunk.x(), chunk.z(), false);
			}
			throw failure;
		}
		return () -> {
			assertEquals(forced, level.setChunkForced(chunk.x(), chunk.z(), !forced));
			System.out.printf("Horde site forced before/after=%s%n", !forced);
		};
	}

	private static Death kill(HeadlessTestServer server, BlockPos pos) {
		var level = server.overworld();
		var participant = new HordeParticipant(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
				level.getGameTime(), -1, 5);
		var member = OrdealEntityTypes.createSweeper(level);
		member.setPos(pos.getCenter());
		member.setNoGravity(true);
		member.setNoAi(true);
		member.setPersistenceRequired();
		assertTrue(level.addFreshEntity(member));
		HordeParticipant.set(member, participant);
		var death = new Death(member.getUUID(), member.life(), participant,
				level.getGameTime() + HordeCleanupUtil.CORPSE_RETENTION_TICKS);
		member.setHealth(0);
		member.die(member.damageSources().genericKill());
		assertTrue(member.isDeadOrDying());
		return death;
	}

	@Test
	void ordinaryCaptureCopiesOnlyExternalOwnership() throws Exception {
		try (var server = HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_MARCH_WORLD")))) {
			var level = server.overworld();
			var mob = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
			assertNotNull(mob);
			assertFalse(HordeParticipant.isEvent(Remains.capture(level, mob)));
			var participant = new HordeParticipant(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
					level.getGameTime(), -1, 5);
			HordeParticipant.set(mob, participant);
			var body = Remains.capture(level, mob);
			assertEquals(participant, HordeParticipant.get(body));
			assertEquals(level.getGameTime() + HordeCleanupUtil.CORPSE_RETENTION_TICKS, body.cleanupAt());
			assertNull(level.getEntity(body.getUUID()));
		}
	}

	@Test
	@Timeout(180)
	void victimWaitsForNearbyFightWithoutJoiningHorde() throws Exception {
		var pos = new BlockPos(8, 240, 8);
		try (var server = HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_MARCH_WORLD")));
				var ignored = loadSite(server, pos)) {
			var level = server.overworld();
			var killer = OrdealEntityTypes.createSweeper(level);
			HordeParticipant.set(killer, new HordeParticipant(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
					level.getGameTime(), -1, 5));
			var survivor = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
			var victim = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
			assertNotNull(survivor);
			assertNotNull(victim);
			survivor.setPos(pos.getCenter());
			victim.setPos(pos.getCenter());
			var key = UUID.randomUUID().toString();
			var targets = HordeSavedData.get(server).targets();
			assertTrue(level.addFreshEntity(survivor));
			try {
				targets.put(key, new HordeTargetAssignment(key, key, level.dimension(), survivor.getUUID(),
						survivor.position(), HordeRules.configured()));
				HordeCleanupUtil.markDeath(victim, killer);
				var body = Remains.capture(level, victim);
				assertFalse(HordeParticipant.isEvent(body));
				assertEquals(level.getGameTime() + HordeCleanupUtil.CORPSE_RETENTION_TICKS, body.cleanupAt());
				body.expireAt(level.getGameTime());
				body.tick();
				assertFalse(body.isRemoved());
				targets.remove(key);
				body.tick();
				assertTrue(body.isRemoved());
			} finally {
				targets.remove(key);
				survivor.discard();
			}
		}
	}

	private record Death(UUID member, long life, HordeParticipant participant, long deadline) {}
}
