package org.unitego.lobecorp.client.photon.playback;

import com.lowdragmc.photon.client.fx.BlockEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.playback.section.SectionedEffectManager;
import org.unitego.lobecorp.network.tc.SpacetimeRiftPayload;
import org.unitego.lobecorp.network.tc.WarpAnchorRiftPayload;
import org.unitego.lobecorp.world.item.tool.WarpAnchorItem;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// 以蓄力者和出发点定位同一个裂缝，复用 Photon 的方块实例生命周期。
public final class WarpAnchorRiftPlayback extends SpacetimeRiftPlayback {
	private static final SectionedEffectManager<UUID> EFFECTS = new SectionedEffectManager<>();
	private static final Map<UUID, Long> HIGHEST_GENERATIONS = new HashMap<>();
	private static Level activeLevel;
	private final UUID owner;
	private final long chargeStart;
	private final long generation;
	private boolean settled;
	private double displayedOpenness = -1;

	private WarpAnchorRiftPlayback(FX definition, Level level, BlockPos pos, WarpAnchorRiftPayload event) {
		super(definition, level, new SpacetimeRiftPayload(level.dimension(), pos, WarpAnchorItem.CHARGE_TICKS, -1, 11), event.tick());
		owner = event.owner();
		chargeStart = event.tick();
		generation = event.generation();
		var feet = event.origin();
		setOffset(new Vector3f((float) (feet.x - pos.getX() - 0.5), (float) (feet.y - pos.getY() - 0.5 + 0.025),
				(float) (feet.z - pos.getZ() - 0.5)));
	}

	public static void receive(Level level, WarpAnchorRiftPayload event) {
		receive(level, event, () -> startRift(level, event));
	}

	static void receive(Level level, WarpAnchorRiftPayload event, Runnable start) {
		if (activeLevel != level) {
			clear();
			activeLevel = level;
		}
		var highest = HIGHEST_GENERATIONS.get(event.owner());
		if (event.phase() == WarpAnchorRiftPayload.Phase.OPEN) {
			if (highest == null || event.generation() > highest) {
				HIGHEST_GENERATIONS.put(event.owner(), event.generation());
				start.run();
			}
			return;
		}
		if (highest == null || highest != event.generation()) {
			return;
		}
		EFFECTS.tick();
		var pos = BlockPos.containing(event.origin());
		var instances = BlockEffectExecutor.CACHE.getOrDefault(pos, List.of());
		for (var instance : instances) {
			if (instance instanceof WarpAnchorRiftPlayback rift && rift.level == level && rift.owner.equals(event.owner())
					&& matchesGeneration(rift.generation, event) && rift.runtime != null) {
				switch (event.phase()) {
					case OPEN -> {
					} // 初次追踪与开始使用可能在同一刻到达。
					case CANCEL -> rift.finish(rift.displayedOpenness);
					case TRANSFER -> rift.finish(1);
				}
				EFFECTS.tick();
				return;
			}
		}
	}

	private static void startRift(Level level, WarpAnchorRiftPayload event) {
		var pos = BlockPos.containing(event.origin());
		var definition = FXHelper.getFX(RESOURCE);
		if (definition != null) {
			var rift = new WarpAnchorRiftPlayback(definition, level, pos, event);
			rift.start();
			EFFECTS.bind(event.owner(), rift.sections);
		} else {
			Lobecorp.LOGGER.warn("Warp Anchor is missing spacetime rift resource {}", RESOURCE);
		}
	}

	public static void clear() {
		EFFECTS.forceCloseAll();
		HIGHEST_GENERATIONS.clear();
		activeLevel = null;
	}

	static boolean matchesGeneration(long generation, WarpAnchorRiftPayload event) {
		return generation == event.generation();
	}

	@Override
	public void updateFXObjectTick(IFXObject object) {
		super.updateFXObjectTick(object);
		if (runtime != null && object == runtime.root) {
			EFFECTS.tick();
		}
	}

	private void finish(double openness) {
		if (settled) {
			return;
		}
		settled = true;
		releaseAtOpeningTick(Math.max(0, openness) * WarpAnchorItem.CHARGE_TICKS);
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
