package org.unitego.lobecorp.network.tc;

import net.minecraft.world.entity.player.Player;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Quaternionf;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxSnapshot;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxShapeType;
import org.unitego.lobecorp.world.hitbox.geometry.IHitboxSize;

import java.util.UUID;

public record HitboxBindingPayload(int id, UUID animationId, String bone, @Nullable String locator,
                                   LcTransform offset, IHitboxSize size, HitboxPurpose purpose,
                                   double startSeconds, double endSeconds,
                                   boolean scaleWithBone) implements IToClientPayload {
	public static final CustomPacketPayload.Type<HitboxBindingPayload> TYPE =
			new CustomPacketPayload.Type<>(Lobecorp.id("hitbox_binding"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HitboxBindingPayload> STREAM_CODEC = new StreamCodec<>() {
		@Override
		public @NonNull HitboxBindingPayload decode(@NonNull RegistryFriendlyByteBuf buffer) {
			int id = buffer.readVarInt();
			UUID animationId = buffer.readUUID();
			String bone = buffer.readUtf();
			@Nullable String locator = buffer.readBoolean() ? buffer.readUtf() : null;
			var position = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
			var rotation = new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
			var scale = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
			var size = HitboxSnapshot.decodeSize(buffer, HitboxShapeType.values()[buffer.readVarInt()]);
			var purpose = HitboxPurpose.values()[buffer.readVarInt()];
			return new HitboxBindingPayload(id, animationId, bone, locator, new LcTransform(position, rotation, scale),
					size, purpose, buffer.readDouble(), buffer.readDouble(), buffer.readBoolean());
		}

		@Override
		public void encode(@NonNull RegistryFriendlyByteBuf buffer, @NonNull HitboxBindingPayload payload) {
			buffer.writeVarInt(payload.id());
			buffer.writeUUID(payload.animationId());
			buffer.writeUtf(payload.bone());
			buffer.writeBoolean(payload.locator() != null);
			if (payload.locator() != null) {
				buffer.writeUtf(payload.locator());
			}
			var position = payload.offset().position();
			buffer.writeDouble(position.x);
			buffer.writeDouble(position.y);
			buffer.writeDouble(position.z);
			var rotation = payload.offset().rotation();
			buffer.writeFloat(rotation.x);
			buffer.writeFloat(rotation.y);
			buffer.writeFloat(rotation.z);
			buffer.writeFloat(rotation.w);
			var scale = payload.offset().scale();
			buffer.writeDouble(scale.x);
			buffer.writeDouble(scale.y);
			buffer.writeDouble(scale.z);
			buffer.writeVarInt(payload.size().type().ordinal());
			HitboxSnapshot.encodeSize(buffer, payload.size());
			buffer.writeVarInt(payload.purpose().ordinal());
			buffer.writeDouble(payload.startSeconds());
			buffer.writeDouble(payload.endSeconds());
			buffer.writeBoolean(payload.scaleWithBone());
		}
	};

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		player.level().getData(LcAttachmentTypes.HITBOX_LEVEL_DATA).bindClient(this);
	}
}
