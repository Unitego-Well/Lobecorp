package org.unitego.lobecorp.world.hitbox;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.network.HitboxDebugSubscriptionPayload;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;
import org.unitego.lobecorp.network.tc.HitboxCreatePayload;
import org.unitego.lobecorp.network.tc.HitboxRemovePayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.entity.skill.effect.EntitySkillEffectDebugInfo;
import org.unitego.seedoflight.api.hitbox.BoxSize;
import org.unitego.seedoflight.api.hitbox.HitboxGeometry;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HitboxDebugSyncTest {
	@Test
	public void sharedGeometryCapturesCurrentPoseWithoutMutatingEarlierSamples() {
		var original = new BoxSize(1, 2, 3);
		var template = new HitboxTemplate(original, _ -> false, _ -> false);
		var instance = new HitboxInstance(template, mock(ServerLevel.class), Vec3.ZERO, 10);
		var first = instance.pose();
		var resized = new BoxSize(4, 5, 6);
		var position = new Vec3(8, 9, 10);
		var rotation = new Vec3(15, 30, 45);
		instance.setSize(resized);
		instance.setPosition(position);
		instance.setRotation(rotation);

		assertEquals(new HitboxGeometry.Pose(original, Vec3.ZERO, Vec3.ZERO), first);
		assertEquals(new HitboxGeometry.Pose(resized, position, rotation), instance.pose());
		assertTrue(HitboxGeometry.boundingBox(instance.pose()).contains(position));
	}

	@Test
	public void onlySubscribedObserversReceiveBaselineAndRangeChanges() {
		var level = mock(ServerLevel.class);
		var observer = mock(ServerPlayer.class);
		var other = mock(ServerPlayer.class);
		when(observer.level()).thenReturn(level);
		when(other.level()).thenReturn(level);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.players()).thenReturn(List.of(observer, other));
		when(level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA)).thenReturn(new HitboxLevelData());
		var size = new BoxSize(1, 1, 1);
		var debugInfo = new EntitySkillEffectDebugInfo("effect", "owner", "skill", 20);
		var hitbox = HitboxManager.create(new HitboxTemplate(size, _ -> false, _ -> false),
				level, Vec3.ZERO, debugInfo.lifetimeTicks());
		hitbox.setEntitySkillEffectDebugInfo(debugInfo);
		var binding = new HitboxBindingPayload(Level.OVERWORLD, hitbox.id(), UUID.randomUUID(), "root", null,
				LcTransform.identity(), size, hitbox.template().purpose(), 0, 1, false);
		hitbox.setClientBinding(binding);

		var recipients = new ArrayList<ServerPlayer>();
		var packets = new ArrayList<Object>();
		var settings = withSettings().mockMaker(MockMakers.INLINE).defaultAnswer(call -> {
			recipients.add(call.getArgument(0));
			packets.add(call.getArgument(1));
			return null;
		});
		try (var network = mockStatic(PacketDistributor.class, settings)) {
			HitboxDebugSync.subscribe(other, new HitboxDebugSubscriptionPayload(Level.NETHER, true, 1));
			HitboxDebugSync.tick(level);
			network.verifyNoInteractions();

			var firstRequest = new HitboxDebugSubscriptionPayload(Level.OVERWORLD, true, 1);
			HitboxDebugSync.subscribe(observer, firstRequest);
			HitboxManager.tick(level);
			assertEquals(List.of(observer, observer, observer), recipients);
			assertEquals(firstRequest, packets.getFirst());
			var create = assertInstanceOf(HitboxCreatePayload.class, packets.get(1));
			assertEquals(0, debugInfo.lifetimeTicks() - create.snapshot().remainingTicks());
			assertEquals(19, hitbox.remainingTicks());
			assertEquals(binding, packets.getLast());

			HitboxDebugSync.subscribe(observer, firstRequest);
			HitboxManager.tick(level);
			assertEquals(3, packets.size());

			when(observer.distanceToSqr(Vec3.ZERO)).thenReturn(65.0 * 65.0);
			HitboxDebugSync.tick(level);
			assertEquals(new HitboxRemovePayload(Level.OVERWORLD, hitbox.id()), packets.getLast());

			when(observer.distanceToSqr(Vec3.ZERO)).thenReturn(0.0);
			HitboxDebugSync.tick(level);
			assertEquals(6, packets.size());
			assertEquals(binding, packets.getLast());

			HitboxDebugSync.subscribe(observer, new HitboxDebugSubscriptionPayload(Level.OVERWORLD, false, 1));
			var reopened = new HitboxDebugSubscriptionPayload(Level.OVERWORLD, true, 2);
			HitboxDebugSync.subscribe(observer, reopened);
			HitboxManager.tick(level);
			assertEquals(reopened, packets.get(6));
			assertInstanceOf(HitboxCreatePayload.class, packets.get(7));
			assertEquals(binding, packets.get(8));

			HitboxDebugSync.subscribe(observer, new HitboxDebugSubscriptionPayload(Level.OVERWORLD, false, 2));
			HitboxManager.remove(level, hitbox.id());
			HitboxDebugSync.tick(level);
			assertEquals(9, packets.size());
			assertTrue(recipients.stream().allMatch(recipient -> recipient == observer));
		} finally {
			HitboxDebugSync.clear(observer);
			HitboxDebugSync.clear(other);
		}
	}
}
