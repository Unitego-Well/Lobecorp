package org.unitego.lobecorp.network.ts.damage;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.ts.IToServerPayload;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.util.entity.damage.ContinuousDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.entity.skill.MeleeControlUtil;
import org.unitego.lobecorp.world.effect.StunMobEffect;

public record DamageActionPayload(Identifier action, String detail, int units) implements IToServerPayload {
	public static final Type<DamageActionPayload> TYPE = new Type<>(Lobecorp.id("damage_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DamageActionPayload> STREAM_CODEC = StreamCodec.of(
			(buffer, value) -> {
				buffer.writeIdentifier(value.action());
				buffer.writeUtf(value.detail(), 128);
				buffer.writeVarInt(value.units());
			}, buffer -> new DamageActionPayload(buffer.readIdentifier(), buffer.readUtf(128), buffer.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		if (!player.isAlive() || units < 1) {
			return;
		}

		var actionType = LcRegistries.DAMAGE_ACTION_TYPE.get(action).orElse(null);
		if (actionType != null && actionType.value().clientReportable()) {
			if (action.equals(DamageActions.ATTACK.getId()) && detail.isEmpty()
					&& !StunMobEffect.preventsActions(player) && !ResourceBreakUtil.preventsCombat(player)) {
				MeleeControlUtil.startNativeSwing(player);
			}
			ContinuousDamageUtil.report(player, actionType, detail, actionType.value().countedCharacters() ? units : 1);
		}
	}
}
