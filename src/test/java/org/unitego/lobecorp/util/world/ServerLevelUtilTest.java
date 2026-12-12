package org.unitego.lobecorp.util.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.attachment.LcAttachments;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServerLevelUtilTest {
	private final MinecraftServer server = mock(MinecraftServer.class, withSettings().mockMaker(MockMakers.INLINE));

	@Test
	void emptyRegistryDoesNotQueryServer() {
		assertTrue(ServerLevelUtil.unloadedLevels(server, Set.of()).isEmpty());
		verifyNoInteractions(server);
	}

	@Test
	void skipsClientAndForeignLevelsAndFindsMissingDimension() {
		var foreign = mock(ServerLevel.class);
		when(foreign.getServer()).thenReturn(mock(MinecraftServer.class));
		var missing = overworld();
		var tracked = Set.of(mock(Level.class), foreign, missing);
		var unloaded = ServerLevelUtil.unloadedLevels(server, tracked);

		assertEquals(List.of(missing), unloaded);
		assertThrows(UnsupportedOperationException.class, unloaded::clear);
		verify(server).getLevel(Level.OVERWORLD);
		verify(server, never()).getAllLevels();
		verify(foreign, never()).dimension();
	}

	@Test
	void pruningReleasesOnlyReplacedWorldWriters() {
		var previous = overworld();
		var current = overworld();
		when(server.getLevel(Level.OVERWORLD)).thenReturn(current);
		var identity = new Object();
		try {
			LcAttachments.claim(previous, identity, new Object());
			LcAttachments.claim(current, identity, new Object());
			assertEquals(List.of(previous), LcAttachments.prune(server));
			assertTrue(LcAttachments.prune(server).isEmpty());
			assertFalse(LcAttachments.tryClaim(current, identity, new Object()));
			assertTrue(LcAttachments.tryClaim(previous, identity, new Object()));
			verify(server, never()).getAllLevels();
		} finally {
			LcAttachments.clear(previous);
			LcAttachments.clear(current);
		}
	}

	private ServerLevel overworld() {
		var level = mock(ServerLevel.class);
		when(level.getServer()).thenReturn(server);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		return level;
	}
}
