package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;

/// -1表示不限时，0表示本tick结算后到期。
public record Lifetime(long remainingTicks) {
	public static final Codec<Lifetime> CODEC = Codec.LONG.xmap(Lifetime::new, Lifetime::remainingTicks);

	public Lifetime {
		if (remainingTicks < -1) {
			remainingTicks = 0;
		}
	}

	public Lifetime advance() {
		return remainingTicks <= 0 ? this : new Lifetime(remainingTicks - 1);
	}
}
