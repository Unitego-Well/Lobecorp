package org.unitego.lobecorp.util.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class GroundUtil {
	/// 查找已加载地面的真实碰撞面；没有碰撞面时返回 null。
	public static @Nullable Vec3 findLoadedGround(ServerLevel level, Vec3 anchor, Entity source) {
		int bottom = level.getMinY();
		for (int y = BlockPos.containing(anchor).getY(); y >= bottom; y--) {
			if (!level.hasChunkAt(BlockPos.containing(anchor.x, y, anchor.z))) {
				return null;
			}
		}
		var hit = level.clip(new ClipContext(anchor.add(0, .1, 0), new Vec3(anchor.x, bottom, anchor.z),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
		return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
	}
}
