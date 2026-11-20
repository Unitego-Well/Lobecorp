package org.unitego.lobecorp.client.animation.player;

import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HeldAnimationSessionTest {
	@Test
	public void replacedPlayerGetsFreshSessionForSameUuid() {
		var id = UUID.randomUUID();
		var old = mock(Player.class);
		var replacement = mock(Player.class);
		when(old.getUUID()).thenReturn(id);
		when(replacement.getUUID()).thenReturn(id);
		var first = LcClientHeldWeaponAnimations.sessionFor(old);
		var second = LcClientHeldWeaponAnimations.sessionFor(replacement);
		assertNotSame(first, second);
		assertSame(second, LcClientHeldWeaponAnimations.sessionFor(replacement));
	}
}
