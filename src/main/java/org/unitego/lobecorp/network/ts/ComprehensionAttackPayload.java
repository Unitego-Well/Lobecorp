package org.unitego.lobecorp.network.ts;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.world.effect.StunMobEffect;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;

public final class ComprehensionAttackPayload implements IToServerPayload {
	public static final ComprehensionAttackPayload INSTANCE = new ComprehensionAttackPayload();
	public static final Type<ComprehensionAttackPayload> TYPE = new Type<>(Lobecorp.id("comprehension_attack"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ComprehensionAttackPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

	private ComprehensionAttackPayload() {
	}

	@Override
	public Type<ComprehensionAttackPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, ServerPlayer player) {
		if (!ResourceBreakUtil.preventsCombat(player) && !StunMobEffect.preventsActions(player)) {
			ComprehensionBack.onAttackInput(player);
		}
	}
}
