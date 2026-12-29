package org.unitego.lobecorp.integration;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeRuntime;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("headless-game")
@EnabledIfEnvironmentVariable(named = "LOBE_MARCH_WORLD", matches = ".+")
class HordeFadeDamageHostTest {
	@Test
	@Timeout(180)
	void fadeProtectsAgainstVoidAndKillWithoutChangingActiveMembers() throws Exception {
		Path world = Path.of(System.getenv("LOBE_MARCH_WORLD"));
		try (HeadlessTestServer server = HeadlessTestServer.startExisting(world)) {
			ServerLevel level = server.overworld();
			checkMember(level, false);
			checkMember(level, true);
		}
	}

	private static void checkMember(ServerLevel level, boolean fading) {
		// 临时实体只作为真实伤害管线的接收者，不加入世界，不强加载区块。
		Mob member = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
		assertNotNull(member);
		UUID id = member.getUUID();
		assertNull(level.getEntity(id));
		try {
			HordeParticipant.set(member, new HordeParticipant(UUID.randomUUID().toString(),
					UUID.randomUUID().toString(), level.getGameTime(), -1, 5));
			if (fading) {
				HordeRuntime.get(level.getServer()).fade(member);
			}
			assertEquals(fading, HordeParticipant.get(member).fading());
			float before = member.getHealth();
			assertEquals(!fading, member.hurtServer(level, member.damageSources().fellOutOfWorld(), 4));
			assertEquals(fading, before == member.getHealth());
			if (fading) {
				member.kill(level);
				assertEquals(before, member.getHealth());
				assertTrue(member.isAlive());
			}
		} finally {
			member.discard();
			assertNull(level.getEntity(id));
		}
	}
}
