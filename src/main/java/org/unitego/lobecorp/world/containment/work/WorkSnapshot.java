package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import org.unitego.lobecorp.world.containment.WorkType;

import java.util.Optional;
import java.util.UUID;

public class WorkSnapshot {
	public enum Phase {
		QUEUED, ACTIVE, COMPLETED, LEFT, CANCELLED, DIED, SHIFT_ENDED
	}

	public enum Grade {
		GOOD, NORMAL, BAD
	}

	private final UUID sessionId;
	private final UUID unitId;
	private final WorkType workType;
	private final Phase phase;
	private final int positiveBoxes;
	private final int negativeBoxes;
	private final int totalBoxes;
	private final int opportunity;
	private final Optional<BlockPos> target;
	private final int elapsedTicks;
	private final int durationTicks;
	private final boolean paused;

	public WorkSnapshot(UUID sessionId, UUID unitId, WorkType workType, Phase phase, int positiveBoxes,
	                    int negativeBoxes, int totalBoxes, int opportunity, Optional<BlockPos> target,
	                    int elapsedTicks, int durationTicks, boolean paused) {
		this.sessionId = sessionId;
		this.unitId = unitId;
		this.workType = workType;
		this.phase = phase;
		this.positiveBoxes = positiveBoxes;
		this.negativeBoxes = negativeBoxes;
		this.totalBoxes = totalBoxes;
		this.opportunity = opportunity;
		this.target = target;
		this.elapsedTicks = elapsedTicks;
		this.durationTicks = durationTicks;
		this.paused = paused;
	}

	public UUID sessionId() { return sessionId; }
	public UUID unitId() { return unitId; }
	public WorkType workType() { return workType; }
	public Phase phase() { return phase; }
	public int positiveBoxes() { return positiveBoxes; }
	public int negativeBoxes() { return negativeBoxes; }
	public int totalBoxes() { return totalBoxes; }
	public int opportunity() { return opportunity; }
	public Optional<BlockPos> target() { return target; }
	public int elapsedTicks() { return elapsedTicks; }
	public int durationTicks() { return durationTicks; }
	public boolean paused() { return paused; }

	boolean sameHudState(WorkSnapshot other) {
		return phase == other.phase && positiveBoxes == other.positiveBoxes && negativeBoxes == other.negativeBoxes
				&& totalBoxes == other.totalBoxes && opportunity == other.opportunity && target.equals(other.target)
				&& durationTicks == other.durationTicks && paused == other.paused;
	}

	public long displayElapsedTicks(long ticksSinceConfirmation) {
		if (phase != Phase.ACTIVE || paused) {
			return elapsedTicks;
		}

		return Math.min(durationTicks, elapsedTicks + Math.max(0L, ticksSinceConfirmation));
	}

	public Optional<Grade> grade() {
		long processed = (long) positiveBoxes + negativeBoxes;
		if (processed == 0 || phase != Phase.COMPLETED && phase != Phase.LEFT) {
			return Optional.empty();
		}

		if (positiveBoxes * 4L >= processed * 3) {
			return Optional.of(Grade.GOOD);
		}

		return Optional.of(positiveBoxes * 2L >= processed ? Grade.NORMAL : Grade.BAD);
	}
}
