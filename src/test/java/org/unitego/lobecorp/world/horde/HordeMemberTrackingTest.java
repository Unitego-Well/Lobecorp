package org.unitego.lobecorp.world.horde;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.Mob;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.world.entity.combat.CombatData;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HordeMemberTrackingTest {
	@Test
	public void hiddenMemberReturnsWithoutASecondJoinEvent() {
		var level = mock(ServerLevel.class);
		var mob = mock(Mob.class);
		var id = UUID.randomUUID();
		when(mob.level()).thenReturn(level);
		when(mob.getUUID()).thenReturn(id);
		var tracking = new HordeMemberTracking();
		var returned = new ArrayList<Mob>();

		tracking.left(mob, (_, _) -> fail());
		tracking.refresh(returned::add, (_, _) -> fail());
		assertTrue(returned.isEmpty());

		when(level.getEntity(id)).thenReturn(mob);
		tracking.refresh(returned::add, (_, _) -> fail());
		tracking.refresh(returned::add, (_, _) -> fail());
		assertEquals(List.of(mob), returned);
	}

	@Test
	public void eventualUnloadAndDirectDiscardReportTheHostReasonOnce() {
		var tracking = new HordeMemberTracking();
		var mob = mock(Mob.class);
		when(mob.getUUID()).thenReturn(UUID.randomUUID());
		var reasons = new ArrayList<RemovalReason>();
		tracking.left(mob, (_, reason) -> reasons.add(reason));
		when(mob.getRemovalReason()).thenReturn(RemovalReason.UNLOADED_TO_CHUNK);
		tracking.refresh(_ -> fail(), (_, reason) -> reasons.add(reason));
		tracking.refresh(_ -> fail(), (_, _) -> fail());

		when(mob.getRemovalReason()).thenReturn(RemovalReason.DISCARDED);
		tracking.left(mob, (_, reason) -> reasons.add(reason));
		assertEquals(List.of(RemovalReason.UNLOADED_TO_CHUNK, RemovalReason.DISCARDED), reasons);
	}

	@Test
	public void missingCombatAffiliationIsRecoveredFromConfirmedMembership() {
		var combat = new CombatData();
		var member = UUID.randomUUID();
		var participant = new HordeParticipant(UUID.randomUUID().toString(), UUID.randomUUID().toString(), 0, -1, 5);
		combat.putFaction("sweepers", Set.of("hostile"));
		participant.ensureAffiliation(combat, member, "sweepers");
		assertEquals(new CombatData.Affiliation("sweepers", participant.eventId()), combat.affiliation(member));
		assertEquals(Set.of("hostile"), combat.faction("sweepers").enemies());
		combat.assign(member, "sweepers", "existing");
		participant.ensureAffiliation(combat, member, "sweepers");
		assertEquals("existing", combat.affiliation(member).group());
	}

	@Test
	public void persistedQuotaSurvivesOnlyLiveMemberUnloads() {
		var member = new HordeParticipant("event", "target", 0, -1, 5);
		var fading = new HordeParticipant("event", "target", 0, 15, 5);
		assertTrue(member.retainsMembership(RemovalReason.UNLOADED_TO_CHUNK, 10));
		assertTrue(member.retainsMembership(RemovalReason.UNLOADED_WITH_PLAYER, 10));
		assertFalse(member.retainsMembership(RemovalReason.CHANGED_DIMENSION, 10));
		assertFalse(member.retainsMembership(RemovalReason.DISCARDED, 10));
		assertFalse(member.retainsMembership(RemovalReason.KILLED, 0));
		assertFalse(member.retainsMembership(RemovalReason.UNLOADED_TO_CHUNK, 0));
		assertFalse(fading.retainsMembership(RemovalReason.UNLOADED_TO_CHUNK, 10));
	}
}
