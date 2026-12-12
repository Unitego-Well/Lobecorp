package org.unitego.lobecorp.client.conductor;

import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.conductor.data.ConductorDirectory;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class ConductorSelection {
	private final Set<UUID> members = new LinkedHashSet<>();
	private final Set<String> targets = new HashSet<>();
	private final Set<String> attackTargets = new HashSet<>();
	private @Nullable List<UUID> ordered;
	private @Nullable ConductorDirectory indexedDirectory;

	List<UUID> ordered() {
		if (ordered == null) {
			ordered = List.copyOf(members);
		}

		return ordered;
	}

	boolean contains(UUID member) {
		return members.contains(member);
	}

	void add(UUID member) {
		if (members.add(member)) {
			invalidate();
		}
	}

	void remove(UUID member) {
		if (members.remove(member)) {
			invalidate();
		}
	}

	void clear() {
		members.clear();
		invalidate();
	}

	void preferTeam(String team, ConductorDirectory directory) {
		if (team.isEmpty()) {
			return;
		}

		var matching = members.stream().filter(member -> {
			var unit = directory.unit(member);
			return unit != null && team.equals(unit.team());
		}).toList();

		if (!matching.isEmpty() && matching.size() != members.size()) {
			members.clear();
			members.addAll(matching);
			invalidate();
		}
	}

	private void invalidate() {
		ordered = null;
		indexedDirectory = null;
		targets.clear();
		attackTargets.clear();
	}

	boolean isTargeted(UUID entity, ConductorDirectory directory) {
		indexTargets(directory);
		return !targets.isEmpty() && targets.contains(entity.toString());
	}

	boolean isAttackTarget(UUID entity, ConductorDirectory directory) {
		indexTargets(directory);
		return !attackTargets.isEmpty() && attackTargets.contains(entity.toString());
	}

	private void indexTargets(ConductorDirectory directory) {
		if (indexedDirectory == directory) {
			return;
		}

		targets.clear();
		attackTargets.clear();
		for (var member : members) {
			var unit = directory.unit(member);
			if (unit == null || unit.target().isEmpty()) {
				continue;
			}

			targets.add(unit.target());
			if (unit.order() == ConductorData.OrderType.ATTACK) {
				attackTargets.add(unit.target());
			}
		}

		indexedDirectory = directory;
	}
}
