package org.unitego.lobecorp.network.tc.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.unitego.lobecorp.attachment.LcAnchorReference;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcAttachmentSnapshot;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.network.tc.attachment.LcAttachmentStatePayload;
import org.unitego.lobecorp.world.item.animation.LcAttachedItemSnapshot;
import org.unitego.lobecorp.world.item.animation.LcAttachedItems;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AttachmentVisibilityTest {
	@Test
	void sharedItemLookupDoesNotLeakOrDiscardAnotherPlayersDisplay() {
		var level = mock(ServerLevel.class);
		var observer = player(level);
		var owner = player(level);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.players()).thenReturn(List.of(observer, owner));
		when(level.getEntity(7)).thenReturn(owner);
		var anchor = new LcAnchorReference(LcAnchorReference.Kind.ENTITY, owner.getUUID(), 7, null, null);
		var identity = LcTransform.identity();
		var id = UUID.randomUUID();
		var binding = mock(LcAttachmentBinding.class);
		when(binding.snapshot()).thenReturn(new LcAttachmentSnapshot(id, anchor, identity, identity, null, 0, false, identity));
		var item = mock(LcAttachedItemSnapshot.class, withSettings().mockMaker(MockMakers.INLINE));
		when(item.bindingId()).thenReturn(id);
		when(item.sameDisplay(item)).thenReturn(true);
		var packets = new ArrayList<LcAttachmentStatePayload>();
		try (var attachments = mockStatic(LcAttachments.class, withSettings().mockMaker(MockMakers.INLINE));
		     var items = mockStatic(LcAttachedItems.class, withSettings().mockMaker(MockMakers.INLINE));
		     var network = mockStatic(PacketDistributor.class, withSettings().mockMaker(MockMakers.INLINE)
				     .defaultAnswer(call -> {
					     packets.add(call.getArgument(1));
					     return null;
				     }))) {
			attachments.when(() -> LcAttachments.bindings(level)).thenReturn(List.of(binding));
			items.when(() -> LcAttachedItems.snapshots(level)).thenReturn(List.of(item));
			try {
				LcAnimationSync.sync(level);
				assertEquals(2, packets.size());
				assertTrue(packets.getFirst().full());
				assertTrue(packets.getFirst().items().isEmpty());
				assertEquals(List.of(item), packets.getLast().items());
				verify(item).bindingId();
				LcAnimationSync.sync(level);
				assertEquals(2, packets.size());

				attachments.when(() -> LcAttachments.bindings(level)).thenReturn(List.of());
				LcAnimationSync.sync(level);
				assertEquals(3, packets.size());
				assertFalse(packets.getLast().full());
				assertEquals(Set.of(id), packets.getLast().removed());
			} finally {
				LcAnimationSync.clear(level);
			}
		}
	}

	private static ServerPlayer player(ServerLevel level) {
		var player = mock(ServerPlayer.class);
		player.connection = mock(ServerGamePacketListenerImpl.class);
		when(player.level()).thenReturn(level);
		when(player.getUUID()).thenReturn(UUID.randomUUID());
		return player;
	}
}
