package org.unitego.lobecorp.util.entity.skill;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class QueenSkillUtilTest {
	@Test
	void keepsPrimaryAndBreaksTiesInEncounterOrder() {
		assertEquals(List.of(99), QueenSkillUtil.withNearestTargets(99, List.of(), Math::abs));
		var result = QueenSkillUtil.withNearestTargets(99, List.of(4, -2, 2, 1), Math::abs);
		assertEquals(List.of(99, 1, -2), result);
		assertThrows(UnsupportedOperationException.class, result::clear);
	}

	@Test
	void matchesStableSortWithOneDistanceEvaluationPerCandidate() {
		var random = new Random(748);
		var candidates = new ArrayList<Integer>();
		for (int index = 0; index < 1024; index++) {
			candidates.add(random.nextInt(101) - 50);
		}
		var calls = new AtomicInteger();
		var result = QueenSkillUtil.withNearestTargets(999, candidates, candidate -> {
			calls.incrementAndGet();
			return Math.abs(candidate);
		});
		assertEquals(candidates.size(), calls.get());
		assertEquals(candidates.stream().sorted(Comparator.comparingInt(Math::abs)).limit(2).toList(), result.subList(1, 3));
	}
}
