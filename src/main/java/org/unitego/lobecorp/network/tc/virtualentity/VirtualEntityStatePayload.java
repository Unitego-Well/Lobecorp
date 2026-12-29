package org.unitego.lobecorp.network.tc.virtualentity;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHostReference;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.seedoflight.api.transform.LcTransform;

public record VirtualEntityStatePayload(Identifier dimension, long serverTick, List<Update> updates, List<Long> removed)
		implements IToClientPayload {
	public static final Type<VirtualEntityStatePayload> TYPE = new Type<>(Lobecorp.id("virtual_entity_state"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VirtualEntityStatePayload> STREAM_CODEC =
			StreamCodec.of(VirtualEntityStatePayload::encode, VirtualEntityStatePayload::decode);

	public VirtualEntityStatePayload {
		updates = List.copyOf(updates);
		removed = List.copyOf(removed);
	}

	private static void encode(RegistryFriendlyByteBuf buffer, VirtualEntityStatePayload payload) {
		Identifier.STREAM_CODEC.encode(buffer, payload.dimension);
		buffer.writeLong(payload.serverTick);
		buffer.writeVarInt(payload.updates.size());
		for (var update : payload.updates) {
			buffer.writeVarLong(update.id());
			buffer.writeBoolean(update instanceof State);
			writeTransform(buffer, update.transform());
			if (update instanceof PoseUpdate pose) {
				buffer.writeBoolean(pose.velocity() != null);
				if (pose.velocity() != null) {
					writeVector(buffer, pose.velocity());
				}
				continue;
			}

			var state = (State) update;
			Identifier.STREAM_CODEC.encode(buffer, state.type);
			buffer.writeLong(state.createdAt);
			buffer.writeVarInt(state.lifetime);
			buffer.writeBoolean(state.appearance != null);
			if (state.appearance != null) {
				buffer.writeBoolean(state.appearance.animation != null);
				if (state.appearance.animation != null) {
					buffer.writeUUID(state.appearance.animation);
				}
				buffer.writeBoolean(state.appearance.texture != null);
				if (state.appearance.texture != null) {
					Identifier.STREAM_CODEC.encode(buffer, state.appearance.texture);
				}
			}
			writeVector(buffer, state.velocity);
			buffer.writeVarInt(state.sourceId);
			buffer.writeVarLong(state.relocation);
			state.host.write(buffer);
			buffer.writeBoolean(state.worldRendered);
			buffer.writeBoolean(state.localTransform != null);
			if (state.localTransform != null) {
				writeTransform(buffer, state.localTransform);
			}
			buffer.writeBoolean(state.modelTarget != null);
			if (state.modelTarget != null) {
				buffer.writeUUID(state.modelTarget);
			}
			buffer.writeByteArray(state.additionalState);
		}
		buffer.writeVarInt(payload.removed.size());
		payload.removed.forEach(buffer::writeVarLong);
	}

	private static VirtualEntityStatePayload decode(RegistryFriendlyByteBuf buffer) {
		var dimension = Identifier.STREAM_CODEC.decode(buffer);
		long tick = buffer.readLong();
		int count = bounded(buffer.readVarInt());
		var updates = new ArrayList<Update>(count);
		for (int index = 0; index < count; index++) {
			long id = buffer.readVarLong();
			boolean full = buffer.readBoolean();
			var transform = readTransform(buffer);
			if (!full) {
				updates.add(new PoseUpdate(id, transform, buffer.readBoolean() ? readVector(buffer) : null));
				continue;
			}

			var type = Identifier.STREAM_CODEC.decode(buffer);
			long created = buffer.readLong();
			int lifetime = buffer.readVarInt();
			Appearance appearance = null;
			if (buffer.readBoolean()) {
				var animation = buffer.readBoolean() ? buffer.readUUID() : null;
				var texture = buffer.readBoolean() ? Identifier.STREAM_CODEC.decode(buffer) : null;
				appearance = new Appearance(animation, texture);
			}
			var velocity = readVector(buffer);
			int sourceId = buffer.readVarInt();
			long relocation = buffer.readVarLong();
			var host = IVirtualEntityHostReference.read(buffer);
			boolean worldRendered = buffer.readBoolean();
			var localTransform = buffer.readBoolean() ? readTransform(buffer) : null;
			UUID modelTarget = buffer.readBoolean() ? buffer.readUUID() : null;
			var additional = buffer.readByteArray(1048576);
			updates.add(new State(id, type, transform, created, lifetime, appearance,
						velocity, sourceId, relocation, host, worldRendered, localTransform, modelTarget, additional));
		}
		int removals = bounded(buffer.readVarInt());
		var removed = new ArrayList<Long>(removals);
		for (int index = 0; index < removals; index++) {
			removed.add(buffer.readVarLong());
		}
		return new VirtualEntityStatePayload(dimension, tick, updates, removed);
	}

	private static int bounded(int value) {
		if (value < 0 || value > 65536) {
			throw new IllegalArgumentException("Invalid virtual entity batch");
		}
		return value;
	}

	private static void writeVector(RegistryFriendlyByteBuf buffer, Vec3 vector) {
		buffer.writeDouble(vector.x);
		buffer.writeDouble(vector.y);
		buffer.writeDouble(vector.z);
	}

	private static Vec3 readVector(RegistryFriendlyByteBuf buffer) {
		return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	private static void writeTransform(RegistryFriendlyByteBuf buffer, LcTransform transform) {
		writeVector(buffer, transform.position());
		var rotation = transform.rotation();
		buffer.writeFloat(rotation.x);
		buffer.writeFloat(rotation.y);
		buffer.writeFloat(rotation.z);
		buffer.writeFloat(rotation.w);
		writeVector(buffer, transform.scale());
	}

	private static LcTransform readTransform(RegistryFriendlyByteBuf buffer) {
		var position = readVector(buffer);
		var rotation = new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
		return new LcTransform(position, rotation, readVector(buffer));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (!player.level().dimension().identifier().equals(dimension)) {
			return;
		}
		var data = VirtualEntities.data(player.level());
		if (!data.acceptState(serverTick, player.level().getGameTime())) {
			return;
		}
		for (long id : removed) {
			var entity = data.mirrors().remove(id);
			if (entity != null) {
				entity.remove();
			}
		}
		for (var update : updates) {
			if (update instanceof PoseUpdate pose) {
				var entity = data.mirrors().get(pose.id());
				if (entity != null && !entity.isRemoved()) {
					data.unindex(entity);
					entity.applyPoseSnapshot(pose.transform());
					if (entity instanceof DynamicVirtualEntity moving && pose.velocity() != null) {
						moving.reconcileMotion(serverTick, pose.velocity());
					}
					data.index(entity);
				}
				continue;
			}

			var state = (State) update;
			var type = LcRegistries.VIRTUAL_ENTITY_TYPE.getValue(state.type);
			if (type == null) {
				continue;
			}
			var entity = data.mirrors().get(state.id);
			boolean fresh = false;
			if (entity == null || entity.isRemoved() || entity.type() != type) {
				if (entity != null) {
					entity.remove();
				}
				entity = type.create(player.level());
				fresh = true;
			}
			if (!fresh) {
				data.unindex(entity);
			}
			long createdAt = data.localTime(state.createdAt);
			entity.applySnapshot(state.transform, createdAt, state.lifetime);
			if (state.appearance != null) {
				entity.setModel(state.appearance.animation, state.appearance.texture);
			}
			entity.applyMountSnapshot(state.host.resolve(player.level()), state.localTransform);
			entity.applySourceId(state.sourceId);
			entity.setWorldRendered(state.worldRendered);
			entity.setModelTarget(state.modelTarget);
			if (state.additionalState.length > 0) {
				var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(state.additionalState), player.level().registryAccess());
				try {
					entity.readAdditionalState(buffer);
				} finally {
					buffer.release();
				}
			}
			if (fresh) {
				entity.attach(state.id, true, createdAt);
				data.mirrors().put(state.id, entity);
			}
			if (entity instanceof DynamicVirtualEntity moving) {
				moving.reconcileMotion(serverTick, state.velocity);
			}
			entity.acceptRelocation(state.relocation);
			data.index(entity);
		}
	}

	public sealed interface Update permits State, PoseUpdate {
		long id();
		LcTransform transform();
	}

	public record PoseUpdate(long id, LcTransform transform, @Nullable Vec3 velocity) implements Update {
		public static PoseUpdate of(VirtualEntity entity) {
			return new PoseUpdate(entity.id(), entity.transform(),
					entity instanceof DynamicVirtualEntity moving ? moving.velocity() : null);
		}
	}

	public record Appearance(@Nullable UUID animation, @Nullable Identifier texture) {
	}

	public record State(long id, Identifier type, LcTransform transform, long createdAt, int lifetime,
	                    @Nullable Appearance appearance, Vec3 velocity, int sourceId, long relocation,
	                    IVirtualEntityHostReference host, boolean worldRendered, @Nullable LcTransform localTransform,
	                    @Nullable UUID modelTarget, byte[] additionalState) implements Update {
		public State {
			additionalState = additionalState.clone();
		}

		@Override
		public byte[] additionalState() {
			return additionalState.clone();
		}

		public static State of(VirtualEntity entity, boolean sendAppearance) {
			var source = entity.source();
			return new State(entity.id(), Objects.requireNonNull(LcRegistries.VIRTUAL_ENTITY_TYPE.getKey(entity.type())),
					entity.transform(), entity.createdGameTime(), entity.lifetimeTicks(),
					sendAppearance ? new Appearance(entity.animation(), entity.texture()) : null,
					entity instanceof DynamicVirtualEntity moving ? moving.velocity() : Vec3.ZERO,
					source == null ? -1 : source.getId(),
					entity.relocation(),
					IVirtualEntityHostReference.of(entity.host()), entity.worldRendered(), entity.localTransform(),
					entity.modelTarget(), additional(entity));
		}

		private static byte[] additional(VirtualEntity entity) {
			if (!entity.hasAdditionalState()) {
				return new byte[0];
			}
			var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), entity.level().registryAccess());
			try {
				entity.writeAdditionalState(buffer);
				var result = new byte[buffer.readableBytes()];
				buffer.readBytes(result);
				return result;
			} finally {
				buffer.release();
			}
		}
	}
}
