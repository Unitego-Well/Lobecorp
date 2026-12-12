package org.unitego.lobecorp.network.tc;

import io.netty.buffer.Unpooled;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.client.hitbox.ClientHitboxDebugSubscription;
import org.unitego.lobecorp.network.HitboxDebugSubscriptionPayload;
import org.unitego.lobecorp.network.IToPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.hitbox.HitboxLevelData;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxSnapshot;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HitboxDimensionPayloadTest {
	private static final int HITBOX_ID = 7;

	@Test
	public void latePacketsCannotAccessTheCurrentDimensionsHitboxWithTheSameId() {
		var context = mock(IPayloadContext.class);
		var player = mock(Player.class);
		var level = mock(ClientLevel.class);
		var data = new HitboxLevelData();
		data.awaitClientDebugReset(1);
		when(context.player()).thenReturn(player);
		when(player.level()).thenReturn(level);
		when(level.isClientSide()).thenReturn(true);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		when(level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA)).thenReturn(data);
		var confirmation = roundTrip(HitboxDebugSubscriptionPayload.STREAM_CODEC,
				new HitboxDebugSubscriptionPayload(Level.OVERWORLD, true, 1));
		ClientHitboxDebugSubscription.acceptConfirmation(confirmation, context);

		var animation = UUID.randomUUID();
		var local = packets(Level.OVERWORLD, animation);
		local.get(0).work(context);
		assertEquals(1, data.clientSnapshots().size());
		assertFalse(data.isClientActive(HITBOX_ID));
		local.get(1).work(context);
		assertTrue(data.isClientActive(HITBOX_ID));
		local.get(2).work(context);
		assertEquals(List.of(local.get(2)), data.clientBindings(animation));

		clearInvocations(level);
		packets(Level.NETHER, UUID.randomUUID()).forEach(payload -> payload.work(context));
		verify(level, never()).getData(LcAttachmentTypes.HITBOX_LEVEL_DATA);
		assertTrue(data.isClientActive(HITBOX_ID));
		assertEquals(List.of(local.get(2)), data.clientBindings(animation));

		local.get(3).work(context);
		assertTrue(data.clientBindings(animation).isEmpty());
		assertTrue(data.clientSnapshots().isEmpty());
	}

	@Test
	public void reopeningDebugWaitsForItsResetAndRejectsOlderBindings() {
		var data = new HitboxLevelData();
		var animation = UUID.randomUUID();
		var local = packets(Level.OVERWORLD, animation);
		var create = (HitboxCreatePayload) local.get(0);
		var update = (HitboxUpdatePayload) local.get(1);
		var binding = (HitboxBindingPayload) local.get(2);

		data.upsertClient(create.snapshot(), 0);
		data.bindClient(binding);
		assertTrue(data.clientSnapshots().isEmpty());
		assertTrue(data.clientBindings().isEmpty());

		data.awaitClientDebugReset(1);
		data.acceptClientDebugReset(1);
		data.upsertClient(update.snapshot(), 1);
		data.bindClient(binding);
		assertTrue(data.isClientActive(HITBOX_ID));
		assertEquals(List.of(binding), data.clientBindings());

		data.clearClientDebug();
		data.upsertClient(update.snapshot(), 2);
		data.bindClient(binding);
		assertFalse(data.isClientActive(HITBOX_ID));
		assertTrue(data.clientSnapshots().isEmpty());
		assertTrue(data.clientBindings().isEmpty());

		data.awaitClientDebugReset(2);
		data.acceptClientDebugReset(1);
		data.upsertClient(update.snapshot(), 3);
		data.bindClient(binding);
		assertFalse(data.isClientActive(HITBOX_ID));
		assertTrue(data.clientBindings().isEmpty());

		data.acceptClientDebugReset(2);
		data.upsertClient(create.snapshot(), 3);
		data.bindClient(binding);
		data.acceptClientDebugReset(2);
		assertEquals(List.of(binding), data.clientBindings());
		assertFalse(data.isClientActive(HITBOX_ID));
	}

	private static List<IToClientPayload> packets(ResourceKey<Level> dimension, UUID animation) {
		var size = new BoxSize(1, 2, 3);
		var purpose = HitboxPurpose.MELEE;
		var preview = new HitboxSnapshot(HITBOX_ID, size, Vec3.ZERO, Vec3.ZERO, purpose, false, 5, null);
		var active = new HitboxSnapshot(HITBOX_ID, size, new Vec3(2, 1, 3), Vec3.ZERO, purpose, true, 4, null);
		var binding = new HitboxBindingPayload(dimension, HITBOX_ID, animation, "right_item", "tip",
				LcTransform.identity(), size, purpose, .25, .75, true);
		return List.of(roundTrip(HitboxCreatePayload.STREAM_CODEC, new HitboxCreatePayload(dimension, preview)),
				roundTrip(HitboxUpdatePayload.STREAM_CODEC, new HitboxUpdatePayload(dimension, active)),
				roundTrip(HitboxBindingPayload.STREAM_CODEC, binding),
				roundTrip(HitboxRemovePayload.STREAM_CODEC, new HitboxRemovePayload(dimension, HITBOX_ID)));
	}

	private static <T extends IToPayload> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload) {
		var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		try {
			codec.encode(buffer, payload);
			var decoded = codec.decode(buffer);
			assertEquals(payload, decoded);
			assertFalse(buffer.isReadable());
			return decoded;
		} finally {
			buffer.release();
		}
	}
}
