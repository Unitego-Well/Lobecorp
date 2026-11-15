package org.unitego.lobecorp.network.continuous;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.damage.continuous.ContinuousDamageState;

/// 使用NeoForge内置附件包、脏集合及初次追踪同步；每次写入完整轻量附件。
public class ContinuousDamageAttachmentSync implements AttachmentSyncHandler<ContinuousDamageState> {
	@Override
	public void write(RegistryFriendlyByteBuf buffer, ContinuousDamageState value, boolean initialSync) {
		ByteBufCodecs.fromCodecWithRegistries(ContinuousDamageState.CODEC).encode(buffer, value);
	}

	@Override
	public ContinuousDamageState read(IAttachmentHolder holder, RegistryFriendlyByteBuf buffer, @Nullable ContinuousDamageState previous) {
		var state = ByteBufCodecs.fromCodecWithRegistries(ContinuousDamageState.CODEC).decode(buffer);
		if (holder instanceof Entity entity) {
			state.syncedAtAge(entity.tickCount);
		}

		return state;
	}
}
