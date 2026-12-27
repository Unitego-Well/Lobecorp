package org.unitego.lobecorp.integration;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.lobecorp.api.horde.Hordes;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.horde.HordeInstance;
import org.unitego.lobecorp.world.horde.HordeSavedData;
import org.unitego.lobecorp.world.horde.HordeStartRequest;
import org.unitego.lobecorp.world.horde.HordeStopMode;
import org.unitego.seedoflight.api.horde.HordeFormation;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/// 走整合服真实事件循环与公开入口。两个模拟玩家在同一世界，连接本身不经过网络。
@Tag("headless-game")
@EnabledIfEnvironmentVariable(named = "LOBE_MARCH_WORLD", matches = ".+")
class MarchHostTest {
	@Test @Timeout(180)
	void startsAdvancesSnapshotsAndStopsOneEvent() throws Exception {
		assertTrue(ModList.get().isLoaded("containment"));
		assertInstanceOf(IndependentMods.class, ModContributions.active());
		try (var server = HeadlessTestServer.startExisting(Path.of(System.getenv("LOBE_MARCH_WORLD")))) {
			var level = server.overworld();
			assertTrue(HordeSavedData.get(server).events().isEmpty());
			boolean forced = level.setChunkForced(0, 0, true);
			try {
				server.loadTickingChunk(new BlockPos(8, 0, 8));
				verify(server, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8));
			} finally {
				if (forced) {
					level.setChunkForced(0, 0, false);
				}
			}
		}
	}

	private static void verify(HeadlessTestServer server, int height) {
		var level = server.overworld();
		var first = server.createDamageablePlayer("MarchOne");
		var second = server.createDamageablePlayer("MarchTwo");
		first.absSnapTo(9, height, 7, 0, 0);
		second.absSnapTo(9, height, 9, 0, 0);
		var request = new HordeStartRequest(new Vec3(2, height, 8), new Vec3(14, height, 8),
				List.of(new Vec3(8, height, 7)), 600, 8);
		var started = Hordes.start(level, MidnightCleanupEncounter.ID, request);
		assertTrue(started.started(), started.message());
		var id = started.eventId();
		try {
			level.addNewPlayer(first);
			level.addNewPlayer(second);
			assertTrue(level.players().containsAll(List.of(first, second)));
			server.tick(8);
			var active = HordeInstance.load(Hordes.snapshot(server, id).data());
			assertTrue(active.tick() > 0);
			assertEquals(HordeFormation.station(active.tick(), active.movementSpeed(), active.route().length()), active.head());
			assertEquals(0, active.tail());
			var data = HordeSavedData.get(server);
			for (int step = 0; step < 56 && !data.memberEvents().containsValue(id); step++) {
				server.tick(1);
			}
			var selected = data.memberEvents().entrySet().stream().filter(entry -> id.equals(entry.getValue())).findFirst();
			assertTrue(selected.isPresent(), () -> "No participant for targets=" + data.targets().size());
			var mob = assertInstanceOf(Sweeper.class, level.getEntity(selected.get().getKey()));
			float before = mob.getHealth();
			assertTrue(mob.hurtServer(level, first.damageSources().playerAttack(first), 4));
			float remaining = mob.getHealth();
			assertTrue(remaining < before);
			mob.hurtServer(level, second.damageSources().playerAttack(second), 4);
			assertEquals(remaining, mob.getHealth());
			System.out.printf("MARCH host targets=%d members=%d health=%.2f after=%.2f%n",
					data.targets().size(), data.memberEvents().size(), before, remaining);
			assertTrue(Hordes.stop(server, id, HordeStopMode.GRACEFUL).stopped());
			server.tick(1);
			var stopped = HordeInstance.load(Hordes.snapshot(server, id).data());
			assertFalse(stopped.running());
			assertTrue(stopped.tail() > 0);
			System.out.printf("MARCH host players=%d tick=%d head=%.3f tail=%.3f%n",
					level.players().size(), stopped.tick(), stopped.head(), stopped.tail());
		} finally {
			Hordes.stop(server, id, HordeStopMode.CLEAR);
			level.removePlayerImmediately(first, Entity.RemovalReason.DISCARDED);
			level.removePlayerImmediately(second, Entity.RemovalReason.DISCARDED);
		}
		assertNull(Hordes.snapshot(server, id));
		assertFalse(HordeSavedData.get(server).memberEvents().containsValue(id));
	}
}
