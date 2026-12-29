package org.unitego.lobecorp.world.entity.abnormalitie;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.ArchiveSection;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.ResearchStage;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ArchiveNameSyncTest {
	private static final String SECRET = "abnormality.ego_abnormalities.big_bird.name";
	private static final String UNKNOWN = ContainmentUiTranslationKeys.UNKNOWN;
	private final ServerLevel level = mock(ServerLevel.class);
	private final StandInAbnormalityEntity subject = mock(StandInAbnormalityEntity.class,
			withSettings().mockMaker(MockMakers.INLINE));

	@AfterEach
	void stop() {
		ArchiveNameSync.clear(mock(ServerStoppedEvent.class, withSettings().mockMaker(MockMakers.INLINE)));
	}

	private ServerPlayer viewer() {
		var viewer = mock(ServerPlayer.class);
		when(viewer.level()).thenReturn(level);
		when(subject.level()).thenReturn(level);
		when(subject.archiveNameFor(viewer)).thenReturn(UNKNOWN);
		return viewer;
	}

	private void refresh() {
		ArchiveNameSync.refresh(mock(ServerTickEvent.Post.class, withSettings().mockMaker(MockMakers.INLINE)));
	}

	@Test
	void onlyAnAuthorizedIdentityStageRevealsTheName() {
		var definition = mock(AbnormalityDefinition.class);
		var identity = Identifier.parse("ego_abnormalities:big_bird/identity");
		var other = Identifier.parse("ego_abnormalities:big_bird/preferences");
		when(definition.researchStages()).thenReturn(List.of(
				new ResearchStage(other, 0, Set.of()),
				new ResearchStage(identity, 1, Set.of(), Map.of(ArchiveSection.NAME, List.of(SECRET)))));
		when(definition.appearance()).thenReturn(Optional.of(Identifier.withDefaultNamespace("slime")));
		assertEquals(UNKNOWN, ArchiveNameSync.name(definition, Optional.empty()));
		assertEquals("entity.minecraft.slime", ArchiveNameSync.name(definition, Optional.of(Set.of())));
		assertEquals("entity.minecraft.slime", ArchiveNameSync.name(definition, Optional.of(Set.of(other))));
		assertEquals(SECRET, ArchiveNameSync.name(definition, Optional.of(Set.of(identity))));
		when(definition.appearance()).thenReturn(Optional.of(Identifier.parse("other:secret")));
		assertEquals(UNKNOWN, ArchiveNameSync.name(definition, Optional.of(Set.of())));
	}

	@Test
	void unlockAndRevocationOnlyUpdateTheAffectedViewer() {
		var supervisor = viewer();
		var visitor = viewer();
		ArchiveNameSync.track(supervisor, subject);
		ArchiveNameSync.track(visitor, subject);
		when(subject.archiveNameFor(supervisor)).thenReturn(SECRET);
		refresh();
		refresh();
		when(subject.archiveNameFor(supervisor)).thenReturn(UNKNOWN);
		refresh();
		verify(subject).sendArchiveName(supervisor, Component.translatable(SECRET));
		verify(subject, times(2)).sendArchiveName(supervisor, Component.translatable(UNKNOWN));
		verify(subject).sendArchiveName(visitor, Component.translatable(UNKNOWN));
		verify(subject, never()).sendArchiveName(visitor, Component.translatable(SECRET));
	}

	@Test
	void trackingRestartsAfterDimensionChangeAndReconnectWithFreshPermissions() {
		var original = viewer();
		var replacement = viewer();
		var id = UUID.randomUUID();
		when(original.getUUID()).thenReturn(id);
		when(replacement.getUUID()).thenReturn(id);
		when(subject.archiveNameFor(original)).thenReturn(SECRET);
		ArchiveNameSync.track(original, subject);
		var elsewhere = mock(ServerLevel.class);
		when(original.level()).thenReturn(elsewhere);
		refresh();
		when(original.level()).thenReturn(level);
		when(subject.archiveNameFor(original)).thenReturn(UNKNOWN);
		refresh();
		verify(subject, never()).sendArchiveName(original, Component.translatable(UNKNOWN));
		ArchiveNameSync.track(original, subject);
		ArchiveNameSync.untrack(original, subject);
		when(subject.archiveNameFor(original)).thenReturn(SECRET);
		ArchiveNameSync.track(replacement, subject);
		refresh();
		verify(subject).sendArchiveName(original, Component.translatable(SECRET));
		verify(subject).sendArchiveName(original, Component.translatable(UNKNOWN));
		verify(subject).sendArchiveName(replacement, Component.translatable(UNKNOWN));
		verify(subject, never()).sendArchiveName(replacement, Component.translatable(SECRET));
	}
}
