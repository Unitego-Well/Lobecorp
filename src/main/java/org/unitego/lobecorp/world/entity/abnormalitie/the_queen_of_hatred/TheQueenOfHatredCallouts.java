package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.QueenCalloutPayload;

import java.util.Locale;

public class TheQueenOfHatredCallouts {
	public static final Identifier POOLS_FILE = Lobecorp.id("callouts/the_queen_of_hatred.json");
	private static final int DEFAULT_COOLDOWN_TICKS = 22;

	private long nextAllowedGameTime;

	public void emit(TheQueenOfHatred queen, CalloutEvent event, boolean force) {
		if (queen.level().isClientSide()) {
			return;
		}

		long gameTime = queen.level().getGameTime();
		if (!force && gameTime < nextAllowedGameTime) {
			return;
		}

		PacketDistributor.sendToPlayersTrackingEntity(queen, new QueenCalloutPayload(queen.getId(), event.poolId(force)));
		nextAllowedGameTime = gameTime + DEFAULT_COOLDOWN_TICKS;
	}

	public enum CalloutEvent {
		ENGAGE(TheQueenOfHatred.PHASE_ONE, true, 2),
		PHASE_ONE_MONOLOGUE(TheQueenOfHatred.PHASE_ONE, false, 1),
		MARK_VILLAIN(0, true, 1),
		PHASE_ONE_SPELL(TheQueenOfHatred.PHASE_ONE, false, 1),
		PHASE_ONE_LASER(TheQueenOfHatred.PHASE_ONE, true, 2),
		PHASE_TWO_TRANSITION(TheQueenOfHatred.PHASE_TWO, true, 3),
		PHASE_TWO_SWEEP_BURST(TheQueenOfHatred.PHASE_TWO, true, 3),
		PHASE_TWO_MONOLOGUE(TheQueenOfHatred.PHASE_TWO, false, 2),
		PHASE_TWO_ATTACK(TheQueenOfHatred.PHASE_TWO, false, 1),
		PHASE_TWO_BREATHER(TheQueenOfHatred.PHASE_TWO, false, 2),
		PHASE_TWO_LASER(TheQueenOfHatred.PHASE_TWO, true, 2),
		PHASE_THREE_TRANSITION(TheQueenOfHatred.PHASE_THREE, true, 4),
		PHASE_THREE_WHISPER(TheQueenOfHatred.PHASE_THREE, false, 2);

		private static final CalloutEvent[] EVENTS = values();
		private static final int PRIORITY_POOL_ID = EVENTS.length;
		private final int forcedPhase;
		private final boolean major;
		private final int volleyCount;

		CalloutEvent(int forcedPhase, boolean major, int volleyCount) {
			this.forcedPhase = forcedPhase;
			this.major = major;
			this.volleyCount = volleyCount;
		}

		private int poolId(boolean force) {
			return force && this == PHASE_THREE_WHISPER ? PRIORITY_POOL_ID : ordinal();
		}

		public static @Nullable CalloutEvent fromPoolId(int poolId) {
			if (isPriorityPool(poolId)) {
				return PHASE_THREE_WHISPER;
			}
			return poolId >= 0 && poolId < EVENTS.length ? EVENTS[poolId] : null;
		}

		public static boolean isPriorityPool(int poolId) {
			return poolId == PRIORITY_POOL_ID;
		}

		public int stylePhase(int currentPhase) {
			return forcedPhase > 0 ? forcedPhase : currentPhase;
		}

		public boolean major() {
			return major;
		}

		public int volleyCount() {
			return volleyCount;
		}

		public String serializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
