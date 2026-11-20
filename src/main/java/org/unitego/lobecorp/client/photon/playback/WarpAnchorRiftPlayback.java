package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.BlockEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.SpacetimeRiftPayload;
import org.unitego.lobecorp.network.tc.WarpAnchorRiftPayload;
import org.unitego.lobecorp.world.item.tool.WarpAnchorItem;

import java.util.List;
import java.util.UUID;

/// 以蓄力者和出发点定位同一个裂缝，复用 Photon 的方块实例生命周期。
public final class WarpAnchorRiftPlayback extends SpacetimeRiftPlayback {
	private final UUID owner;
	private final long chargeStart;
	private boolean settled;
	private double displayedOpenness = -1;

	private WarpAnchorRiftPlayback(FX definition, Level level, BlockPos pos, WarpAnchorRiftPayload event) {
		super(definition, level, new SpacetimeRiftPayload(level.dimension(), pos, WarpAnchorItem.CHARGE_TICKS, -1, 11), event.tick());
		owner = event.owner();
		chargeStart = event.tick();
		var feet = event.origin();
		setOffset(new Vector3f((float) (feet.x - pos.getX() - 0.5), (float) (feet.y - pos.getY() - 0.5 + 0.025),
				(float) (feet.z - pos.getZ() - 0.5)));
	}

	public static void receive(Level level, WarpAnchorRiftPayload event) {
		var pos = BlockPos.containing(event.origin());
		var instances = BlockEffectExecutor.CACHE.getOrDefault(pos, List.of());
		for (var instance : instances) {
			if (instance instanceof WarpAnchorRiftPlayback rift && rift.level == level && rift.owner.equals(event.owner())
					&& rift.runtime != null && rift.runtime.isValid() && !rift.runtime.sections().isReleased()) {
				switch (event.phase()) {
					case OPEN -> {
					} // 初次追踪与开始使用可能在同一刻到达。
					case CANCEL -> rift.finish(rift.displayedOpenness);
					case TRANSFER -> rift.finish(1);
				}
				return;
			}
		}
		if (event.phase() == WarpAnchorRiftPayload.Phase.OPEN) {
			var definition = FXHelper.getFX(RESOURCE);
			if (definition != null) {
				new WarpAnchorRiftPlayback(definition, level, pos, event).start();
			} else {
				Lobecorp.LOGGER.warn("迁跃锚缺少时空裂缝资源 {}", RESOURCE);
			}
		}
	}

	private void finish(double openness) {
		settled = true;
		releaseAtOpeningTick(openness * WarpAnchorItem.CHARGE_TICKS);
	}

	static double chargingOpenness(long elapsedTicks) {
		return Math.clamp(elapsedTicks, 0L, WarpAnchorItem.CHARGE_TICKS - 1L) / (double) WarpAnchorItem.CHARGE_TICKS;
	}

	@Override
	protected void updateSurface(double openness, float alpha) {
		// 最后一刻交给服务端的传送确认；完整轮廓也随开度增长，长枝提前长成时仍能看见变化。
		if (!settled && !runtime.sections().isReleased()) {
			openness = chargingOpenness(level.getGameTime() - chargeStart);
		}
		if (openness != displayedOpenness) {
			runtime.root.updateScale(new Vector3f((float) (0.8 + 0.2 * openness)));
			displayedOpenness = openness;
		}
		super.updateSurface(openness, alpha);
	}
}
