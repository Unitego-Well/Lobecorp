package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.unitego.containment.WarpAnchorRift;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class WarpAnchorRiftPlaybackTest {
	@Test
	void olderOpenAtAnotherPositionIsRejectedUntilWorldStateIsCleared() {
		var level = mock(Level.class);
		var owner = UUID.randomUUID();
		var newer = new WarpAnchorRift(Level.OVERWORLD, owner, Vec3.ZERO, WarpAnchorRift.Phase.OPEN, 20, 2);
		var older = new WarpAnchorRift(Level.OVERWORLD, owner, new Vec3(16, 0, 0), WarpAnchorRift.Phase.OPEN, 10, 1);
		var started = new ArrayList<WarpAnchorRift>();
		try {
			WarpAnchorRiftPlayback.receive(level, newer, () -> started.add(newer));
			WarpAnchorRiftPlayback.receive(level, older, () -> started.add(older));
			assertEquals(List.of(newer), started);
			WarpAnchorRiftPlayback.clear();
			WarpAnchorRiftPlayback.receive(level, older, () -> started.add(older));
			assertEquals(List.of(newer, older), started);
		} finally {
			WarpAnchorRiftPlayback.clear();
		}
	}
}
