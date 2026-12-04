package org.unitego.lobecorp.world.horde;

import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockMakers;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.encounter.LcEncounters;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.world.entity.combat.CombatData;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HordeLegacyMembershipTest {
	private final UUID targetId = UUID.randomUUID();
	private final UUID memberId = UUID.randomUUID();
	private final Map<UUID, Entity> visible = new HashMap<>();
	private final ServerLevel level = mock(ServerLevel.class);
	private final MinecraftServer server = mock(MinecraftServer.class, withSettings().mockMaker(MockMakers.INLINE)
			.defaultAnswer(call -> switch (call.getMethod().getName()) {
				case "overworld" -> level;
				case "getAllLevels" -> List.of(level);
				default -> RETURNS_DEFAULTS.answer(call);
			}));
	private HordeRuntime runtime;
	private HordeSavedData data;
	private CombatData combat;
	private IHordeProfile profile;
	private HordeInstance event;
	private HordeTargetAssignment allocation;
	private Mob member;

	@BeforeEach
	public void setUp(@TempDir Path directory) {
		when(level.getServer()).thenReturn(server);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.getDataStorage()).thenReturn(new SavedDataStorage(level, directory, null, null));
		when(level.getEntity(any(UUID.class))).thenAnswer(call -> visible.get(call.getArgument(0, UUID.class)));
		data = HordeSavedData.get(server);
		combat = CombatData.get(server);
		runtime = HordeRuntime.get(server);
		profile = LcEncounters.MIDNIGHT_CLEANUP.get().get().hordeProfile();
		var rules = new HordeRules(6000, 64, 8, 1, 3, 100, 100, 100, 40, 20, 5, 20, 8, 40, 4);
		event = new HordeInstance(UUID.randomUUID(), profile.id(), Level.OVERWORLD, rules,
				HordeRoute.create(List.of(Vec3.ZERO, new Vec3(16, 0, 0))));
		data.events().put(event.id(), event);
		allocation = allocation(HordeTargetAssignment.domainKey(Level.OVERWORLD, profile));
		combat.putFaction(profile.faction(), Set.of());
		var target = mock(LivingEntity.class);
		when(target.level()).thenReturn(level);
		when(target.getUUID()).thenReturn(targetId);
		when(target.position()).thenReturn(Vec3.ZERO);
		when(target.isAlive()).thenReturn(true);
		when(target.isAttackable()).thenReturn(true);
		when(target.attackable()).thenReturn(true);
		when(target.getAttributeValue(Attributes.MAX_HEALTH)).thenReturn(80D);
		visible.put(targetId, target);
		member = member(memberId);
	}

	private HordeTargetAssignment allocation(String domain) {
		var result = new HordeTargetAssignment(domain + "|" + targetId, domain, targetId, Vec3.ZERO, event.rules());
		data.targets().put(result.key, result);
		return result;
	}

	private Mob member(UUID id) {
		var mob = mock(Zombie.class, withSettings().mockMaker(MockMakers.INLINE));
		when(mob.getUUID()).thenReturn(id);
		when(mob.level()).thenReturn(level);
		when(mob.isAlive()).thenReturn(true);
		when(mob.isPersistenceRequired()).thenReturn(true);
		when(mob.getSpawnType()).thenReturn(EntitySpawnReason.COMMAND);
		doReturn(OrdealEntityTypes.SWEEPER.get()).when(mob).getType();
		when(mob.position()).thenReturn(Vec3.ZERO);
		var brain = mock(Brain.class);
		doReturn(brain).when(mob).getBrain();
		when(mob.hasData(LcAttachmentTypes.HORDE_PARTICIPANT)).thenReturn(true);
		when(mob.getData(LcAttachmentTypes.HORDE_PARTICIPANT)).thenReturn(
				new HordeParticipant(event.id().toString(), targetId.toString(), 0, -1, 5));
		return mob;
	}

	@Test
	public void bothLostIndicesRecoverOnlyTheBodyAdmittedByTheHost() {
		combat.assign(memberId, profile.faction(), event.id().toString());
		assertFalse(runtime.join(member, false));
		assertTrue(runtime.join(member, true));
		var duplicate = member(memberId);
		assertTrue(runtime.join(duplicate, true));
		runtime.refreshMemberTracking();
		assertTrue(data.memberEvents().isEmpty());
		assertEquals(0, allocation.occupied());

		visible.put(memberId, member);
		runtime.refreshMemberTracking();
		assertEquals(event.id(), data.memberEvents().get(memberId));
		assertEquals(Set.of(memberId), allocation.members);
		assertEquals(1, allocation.quota);
		verify(duplicate, never()).setTarget(any());
		assertFalse(runtime.join(duplicate, true));
		runtime.refreshMemberTracking();
		assertEquals(1, data.occupied(targetId));
	}

	@Test
	public void emptySlotAndEntityAttachmentAloneDoNotProveMembership() {
		assertFalse(runtime.join(member, true));
		combat.assign(memberId, profile.faction(), UUID.randomUUID().toString());
		assertFalse(runtime.join(member, true));
		combat.assign(memberId, profile.faction(), event.id().toString());
		var differentEvent = UUID.randomUUID();
		data.memberEvents().put(memberId, differentEvent);
		assertFalse(runtime.join(member, true));
		assertEquals(differentEvent, data.memberEvents().get(memberId));
		data.memberEvents().remove(memberId);
		var differentTarget = allocation("minecraft:overworld|lobecorp:other|other");
		differentTarget.members.add(memberId);
		assertFalse(runtime.join(member, true));
		assertTrue(allocation.members.isEmpty());
		assertEquals(Set.of(memberId), differentTarget.members);
	}

	@Test
	public void reservationsAndMembersInOtherDomainsCountBeforeAndAfterAdmission() {
		data.memberEvents().put(memberId, event.id());
		allocation.reservations = 1;
		assertFalse(runtime.join(member, true));
		allocation.reservations = 0;
		var other = allocation("minecraft:the_nether|lobecorp:other|other");
		other.members.add(UUID.randomUUID());
		other.reservations = 1;
		assertFalse(runtime.join(member, true));
		other.reservations = 0;
		assertTrue(runtime.join(member, true));
		allocation.reservations = 1;
		visible.put(memberId, member);
		runtime.refreshMemberTracking();
		verify(member).discard();
		assertTrue(allocation.members.isEmpty());
		assertEquals(1, allocation.reservations);
		assertEquals(event.id(), data.memberEvents().get(memberId));
	}

	@Test
	public void anExistingTargetSlotIsNotCountedTwiceWhenRestoringTheOwner() {
		allocation.members.add(memberId);
		var target = visible.remove(targetId);
		assertTrue(runtime.join(member, true));
		visible.put(targetId, target);
		visible.put(memberId, member);
		runtime.refreshMemberTracking();
		assertEquals(event.id(), data.memberEvents().get(memberId));
		assertEquals(1, allocation.occupied());
		assertEquals(event.id().toString(), combat.affiliation(memberId).group());
	}

	@Test
	public void survivingEventMembershipRestoresAndPersistsOneTargetSlot() {
		data.memberEvents().put(memberId, event.id());
		assertTrue(runtime.join(member, true));
		visible.put(memberId, member);
		runtime.refreshMemberTracking();

		var saved = HordeSavedData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
		var reloaded = HordeSavedData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
		assertEquals(event.id(), reloaded.memberEvents().get(memberId));
		assertEquals(Set.of(memberId), reloaded.targets().get(allocation.key).members);
		assertEquals(1, reloaded.occupied(targetId));
		assertEquals(event.id().toString(), combat.affiliation(memberId).group());
	}

	@Test
	public void differentDimensionsSourcesAndRetiringEventsAreRejected() {
		combat.assign(memberId, profile.faction(), event.id().toString());
		when(level.dimension()).thenReturn(Level.NETHER);
		assertFalse(runtime.join(member, true));
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		doReturn(EntityType.COW).when(member).getType();
		assertFalse(runtime.join(member, true));
		doReturn(OrdealEntityTypes.SWEEPER.get()).when(member).getType();
		when(member.getSpawnType()).thenReturn(EntitySpawnReason.NATURAL);
		assertFalse(runtime.join(member, true));
		when(member.getSpawnType()).thenReturn(null);
		assertFalse(runtime.join(member, true));
		when(member.getSpawnType()).thenReturn(EntitySpawnReason.COMMAND);
		when(member.isPersistenceRequired()).thenReturn(false);
		assertFalse(runtime.join(member, true));
		when(member.isPersistenceRequired()).thenReturn(true);
		var active = HordeParticipant.get(member);
		when(member.getData(LcAttachmentTypes.HORDE_PARTICIPANT)).thenReturn(
				new HordeParticipant(active.eventId(), active.targetId(), 0, 5, 5));
		assertFalse(runtime.join(member, true));
		when(member.getData(LcAttachmentTypes.HORDE_PARTICIPANT)).thenReturn(active);
		assertTrue(runtime.join(member, true));
		event.stop();
		visible.put(memberId, member);
		runtime.refreshMemberTracking();
		verify(member).discard();
		assertTrue(data.memberEvents().isEmpty());
		assertTrue(allocation.members.isEmpty());
	}
}
