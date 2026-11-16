package org.unitego.lobecorp.client.conductor.world;

import net.minecraft.world.level.chunk.LevelChunk;
import org.unitego.lobecorp.api.NoMixinException;

/// 原版缓存替换区块时保留仍受观察的区块光照和实体状态。
public interface ConductorChunkCacheAccess {
	default boolean lobecorp$retainConductorChunk(LevelChunk chunk) {
		throw new NoMixinException();
	}
}
