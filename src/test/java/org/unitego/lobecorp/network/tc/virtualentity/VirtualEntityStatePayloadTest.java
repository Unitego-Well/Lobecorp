package org.unitego.lobecorp.network.tc.virtualentity;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHostReference;
import org.unitego.seedoflight.api.transform.LcTransform;

import static org.junit.jupiter.api.Assertions.*;

public class VirtualEntityStatePayloadTest {
	@Test
	void poseUpdatesOmitBaselineAndAppearanceCanChangeIndependently() {
		var animation = UUID.randomUUID();
		var initialAppearance = new VirtualEntityStatePayload.Appearance(animation, null);
		var initial = state(initialAppearance);
		var pose = new VirtualEntityStatePayload.PoseUpdate(1, LcTransform.identity(), null);
		assertTrue(roundTrip(pose).bytes() < roundTrip(initial).bytes());
		assertNull(assertInstanceOf(VirtualEntityStatePayload.PoseUpdate.class, roundTrip(pose).update()).velocity());
		assertEquals(initialAppearance, assertInstanceOf(VirtualEntityStatePayload.State.class,
				roundTrip(initial).update()).appearance());
		assertNull(assertInstanceOf(VirtualEntityStatePayload.State.class, roundTrip(state(null)).update()).appearance());
		var clearAppearance = new VirtualEntityStatePayload.Appearance(null, null);
		assertEquals(clearAppearance, assertInstanceOf(VirtualEntityStatePayload.State.class,
				roundTrip(state(clearAppearance)).update()).appearance());
	}

	private static VirtualEntityStatePayload.State state(VirtualEntityStatePayload.Appearance appearance) {
		return new VirtualEntityStatePayload.State(1, Identifier.withDefaultNamespace("test"), LcTransform.identity(),
				12, 40, appearance, Vec3.ZERO, -1, 0, new IVirtualEntityHostReference.World(),
				true, null, null, new byte[0]);
	}

	private static Decoded roundTrip(VirtualEntityStatePayload.Update update) {
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
				RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
		try {
			var payload = new VirtualEntityStatePayload(Identifier.withDefaultNamespace("overworld"), 20,
					List.of(update), List.of());
			VirtualEntityStatePayload.STREAM_CODEC.encode(buffer, payload);
			int bytes = buffer.readableBytes();
			var decoded = VirtualEntityStatePayload.STREAM_CODEC.decode(buffer);
			assertFalse(buffer.isReadable());
			return new Decoded(decoded.updates().getFirst(), bytes);
		} finally {
			buffer.release();
		}
	}

	private record Decoded(VirtualEntityStatePayload.Update update, int bytes) {
	}
}
