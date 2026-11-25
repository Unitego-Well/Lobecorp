package org.unitego.lobecorp.conductor.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.conductor.config.ConductorRules;
import org.unitego.lobecorp.conductor.data.ConductorData;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ConductorObservationTest {
	@Test
	public void focusReplacesSubscriptionsAndRequiresTheSameLiveObserver() {
		var data = spy(new ConductorData());
		var level = mock(ServerLevel.class);
		var observer = mock(ServerPlayer.class);
		var viewerId = UUID.randomUUID();
		var first = UUID.randomUUID();
		var second = UUID.randomUUID();
		var unit = new ConductorData.Unit("minecraft:overworld", "team", ConductorData.BehaviorState.IDLE,
				ConductorData.OrderType.NONE, "", 0, 0, 0, 0, 0, ConductorData.AttackState.AUTO, "",
				new ConductorData.Position(0, 0, 0), ConductorData.MoveResult.NONE, 0, ConductorData.CombatBehavior.NEUTRAL);
		doReturn(unit).when(data).unit(first);
		doReturn(unit).when(data).unit(second);
		when(observer.getUUID()).thenReturn(viewerId);
		when(observer.level()).thenReturn(level);
		when(observer.isAlive()).thenReturn(true);

		ConductorView.observeAbilities(observer, data, List.of(first));
		assertTrue(ConductorView.observedAbilities(observer, data).isEmpty());
		data.runtime.views.put(viewerId, new ConductorView.State(observer));
		ConductorView.observeAbilities(observer, data, List.of(first, second, UUID.randomUUID()));
		assertEquals(Set.of(first, second), ConductorView.observedAbilities(observer, data));
		ConductorView.observeAbilities(observer, data, List.of(second));
		assertEquals(Set.of(second), ConductorView.observedAbilities(observer, data));
		ConductorView.observeAbilities(observer, data, List.of());
		assertTrue(ConductorView.observedAbilities(observer, data).isEmpty());

		ConductorView.observeAbilities(observer, data, List.of(first));
		var replacement = mock(ServerPlayer.class);
		when(replacement.getUUID()).thenReturn(viewerId);
		when(replacement.level()).thenReturn(level);
		when(replacement.isAlive()).thenReturn(true);
		assertTrue(ConductorView.observedAbilities(replacement, data).isEmpty());
		when(level.getGameTime()).thenReturn(ConductorRules.VIEW_TIMEOUT_TICKS + 1L);
		assertTrue(ConductorView.observedAbilities(observer, data).isEmpty());
	}
}
