package org.unitego.lobecorp.network.tc.equipment;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.particle.equipment.SolemnMuzzleParticles;
import org.unitego.lobecorp.network.tc.IToClientPayload;

@NullMarked
public record SolemnShotPayload(int shooterId, boolean left, Item gun) implements IToClientPayload {
	public static final Type<SolemnShotPayload> TYPE = new Type<>(Lobecorp.id("solemn_shot"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SolemnShotPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SolemnShotPayload::shooterId,
			ByteBufCodecs.BOOL, SolemnShotPayload::left,
			ByteBufCodecs.registry(Registries.ITEM), SolemnShotPayload::gun,
			SolemnShotPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (player.level().getEntity(shooterId) instanceof Player shooter) {
			SolemnMuzzleParticles.fired(shooter, left ? HumanoidArm.LEFT : HumanoidArm.RIGHT, gun);
		}
	}
}
