package org.unitego.lobecorp.world.entity.damage;

import com.mojang.serialization.Codec;

/// 耗尽等待的截止刻随存档保留，常规等待和恢复间隔在服务端运行时推进。
public class ResourceRecoveryState {
	public static final Codec<ResourceRecoveryState> CODEC =
			Codec.LONG.xmap(ResourceRecoveryState::new, ResourceRecoveryState::soulDepletedUntil);
	private final long[] next = new long[2];
	private long soulDepletedUntil;

	public ResourceRecoveryState() {
		this(0);
	}

	private ResourceRecoveryState(long soulDepletedUntil) {
		this.soulDepletedUntil = soulDepletedUntil;
	}

	public long next(int channel) {
		return next[channel];
	}

	public void schedule(int channel, long tick) {
		next[channel] = tick;
	}

	public void delayUntil(int channel, long tick) {
		next[channel] = Math.max(next[channel], tick);
	}

	public long soulDepletedUntil() {
		return soulDepletedUntil;
	}

	public void setSoulDepletedUntil(long tick) {
		soulDepletedUntil = tick;
	}
}
