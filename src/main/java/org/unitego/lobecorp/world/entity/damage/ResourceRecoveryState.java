package org.unitego.lobecorp.world.entity.damage;

/// 服务端两通道计时，不逐 tick 同步。
public class ResourceRecoveryState {
	private final long[] next = new long[2];

	public long next(int channel) {
		return next[channel];
	}

	public void schedule(int channel, long tick) {
		next[channel] = tick;
	}
}
