package org.unitego.lobecorp.world.horde;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class HordeRegionGroup {
	private static final double CONTACT_ALLOWANCE = 2;
	private final List<HordeTargetAssignment> members;
	private final UUID region;

	private HordeRegionGroup(List<HordeTargetAssignment> members) {
		this.members = members;
		var leader = members.stream().map(member -> member.target).min(UUID::compareTo).orElseThrow();
		region = HordeTargetAssignment.regionId(members.getFirst().domain, leader);
	}

	static List<HordeRegionGroup> partition(Collection<HordeTargetAssignment> targets) {
		if (targets.isEmpty()) {
			return List.of();
		}

		double largestMargin = targets.stream().mapToDouble(target -> target.rules.regionMargin()).max().orElseThrow();
		double cellSize = 2 * largestMargin + CONTACT_ALLOWANCE;
		Map<Cell, Set<HordeTargetAssignment>> pending = new HashMap<>();
		for (var target : targets) {
			pending.computeIfAbsent(Cell.of(target, cellSize), _ -> new LinkedHashSet<>()).add(target);
		}

		var groups = new ArrayList<HordeRegionGroup>();
		for (var start : targets) {
			if (!pending.get(Cell.of(start, cellSize)).remove(start)) {
				continue;
			}

			var members = new ArrayList<HordeTargetAssignment>();
			members.add(start);
			for (int index = 0; index < members.size(); index++) {
				collectNeighbors(members.get(index), cellSize, pending, members);
			}
			groups.add(new HordeRegionGroup(members));
		}
		return groups;
	}

	private static void collectNeighbors(HordeTargetAssignment current, double cellSize,
	                                     Map<Cell, Set<HordeTargetAssignment>> pending, List<HordeTargetAssignment> members) {
		var cell = Cell.of(current, cellSize);
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				var candidates = pending.get(new Cell(current.domain, cell.column + offsetX, cell.row + offsetZ));
				if (candidates != null && !candidates.isEmpty()) {
					collectCell(current, candidates, members);
				}
			}
		}
	}

	private static void collectCell(HordeTargetAssignment current, Set<HordeTargetAssignment> candidates,
	                                List<HordeTargetAssignment> members) {
		var iterator = candidates.iterator();
		while (iterator.hasNext()) {
			var other = iterator.next();
			double radius = current.rules.regionMargin() + other.rules.regionMargin() + CONTACT_ALLOWANCE;
			if (current.position.distanceToSqr(other.position) <= radius * radius) {
				iterator.remove();
				members.add(other);
			}
		}
	}

	void update(long clock) {
		boolean merging = members.stream().anyMatch(member -> region.equals(member.region));
		for (var member : members) {
			if (!merging) {
				if (member.splitSince < 0) {
					member.splitSince = clock;
					continue;
				}

				if (clock - member.splitSince < member.rules.splitTicks()) {
					continue;
				}
				merging = true;
			}
			member.region = region;
			member.splitSince = -1;
		}
	}

	private record Cell(String domain, int column, int row) {
		static Cell of(HordeTargetAssignment target, double size) {
			return new Cell(target.domain, (int) Math.floor(target.position.x / size), (int) Math.floor(target.position.z / size));
		}
	}
}
