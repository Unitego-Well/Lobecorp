package org.unitego.lobecorp.world.horde;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HordeRegionGroupTest {
	@Test
	void largeMarginsJoinAcrossSeveralOldCellsAndSplitOnlyAfterDeadline() {
		var leader = target(1, "a", new Vec3(-1, 0, 0), 64);
		var follower = target(2, "a", new Vec3(129, 0, 0), 64);
		var original = follower.region;
		var groups = HordeRegionGroup.partition(List.of(follower, leader));
		assertEquals(1, groups.size());
		groups.getFirst().update(10);
		assertEquals(leader.region, follower.region);

		follower.position = new Vec3(130, 0, 0);
		groups = HordeRegionGroup.partition(List.of(follower, leader));
		assertEquals(2, groups.size());
		groups.forEach(group -> group.update(11));
		groups.forEach(group -> group.update(15));
		assertEquals(leader.region, follower.region);
		groups.forEach(group -> group.update(16));
		assertEquals(original, follower.region);
		assertEquals(-1, follower.splitSince);
	}

	@Test
	void spatialGroupingMatchesAllPairsAcrossDomainsHeightsAndMixedMargins() {
		var random = new Random(73412);
		var targets = new ArrayList<HordeTargetAssignment>();
		for (int index = 0; index < 160; index++) {
			var position = new Vec3(random.nextInt(900) - 450, random.nextInt(240), random.nextInt(900) - 450);
			targets.add(target(index, "domain" + index % 3, position, random.nextInt(129)));
		}

		var expected = targets.stream().map(target -> target.target).toArray(UUID[]::new);
		for (int left = 0; left < targets.size(); left++) {
			var first = targets.get(left);
			for (int right = 0; right < left; right++) {
				var second = targets.get(right);
				double reach = first.rules.regionMargin() + second.rules.regionMargin() + 2;
				if (!first.domain.equals(second.domain) || first.position.distanceTo(second.position) > reach) {
					continue;
				}

				var firstId = expected[left];
				var secondId = expected[right];
				var leader = firstId.compareTo(secondId) < 0 ? firstId : secondId;
				for (int index = 0; index <= left; index++) {
					if (expected[index].equals(firstId) || expected[index].equals(secondId)) {
						expected[index] = leader;
					}
				}
			}
		}

		HordeRegionGroup.partition(targets.reversed()).forEach(group -> group.update(10));
		for (int index = 0; index < targets.size(); index++) {
			var target = targets.get(index);
			assertEquals(HordeTargetAssignment.regionId(target.domain, expected[index]), target.region);
		}
	}

	private static HordeTargetAssignment target(int index, String domain, Vec3 position, double margin) {
		var rules = new HordeRules(6000, 64, 8, 1, 3, 100, 100, 100, 40, 20, 8, 40, margin, 5, 4);
		var id = new UUID(0, index);
		return new HordeTargetAssignment(domain + id, domain, Level.OVERWORLD, id, position, rules);
	}
}
