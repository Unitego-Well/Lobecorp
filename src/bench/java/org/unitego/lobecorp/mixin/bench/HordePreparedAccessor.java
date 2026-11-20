package org.unitego.lobecorp.mixin.bench;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/// 跑分读取已提交批次的数量，并排除替换远景卡片的高模细节。
@Mixin(targets = "org.unitego.lobecorp.client.horde.HordeGpuRenderer$Prepared", remap = false)
public interface HordePreparedAccessor {
	@Accessor("count")
	int lobecorp$instanceCount();

	@Accessor("material")
	int lobecorp$material();
}
