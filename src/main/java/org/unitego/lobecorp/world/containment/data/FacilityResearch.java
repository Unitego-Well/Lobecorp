package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public class FacilityResearch {
	private static final Codec<Set<Identifier>> IDS = Identifier.CODEC.listOf().xmap(Set::copyOf, List::copyOf);
	public static final Codec<FacilityResearch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			NON_NEGATIVE_LONG.fieldOf("points").forGetter(FacilityResearch::points),
			IDS.fieldOf("archive_stages").forGetter(FacilityResearch::archiveStages),
			IDS.fieldOf("blueprints").forGetter(FacilityResearch::blueprints)
	).apply(instance, FacilityResearch::new));
	public static final FacilityResearch EMPTY = new FacilityResearch(0, Set.of(), Set.of());

	private final long points;
	private final Set<Identifier> archiveStages;
	private final Set<Identifier> blueprints;

	private FacilityResearch(long points, Set<Identifier> archiveStages, Set<Identifier> blueprints) {
		this.points = points;
		this.archiveStages = Set.copyOf(archiveStages);
		this.blueprints = Set.copyOf(blueprints);
	}

	public long points() {
		return points;
	}

	public Set<Identifier> archiveStages() {
		return archiveStages;
	}

	public Set<Identifier> blueprints() {
		return blueprints;
	}

	public boolean canManufacture(AbnormalityDefinition definition, Identifier id) {
		return blueprints.contains(id) && definition.blueprints().containsKey(id);
	}

	public FacilityResearch award(long amount) {
		return new FacilityResearch(Math.addExact(points, amount), archiveStages, blueprints);
	}

	public FacilityResearch unlock(AbnormalityDefinition.ResearchStage stage) {
		if (archiveStages.contains(stage.id()) || stage.requiredPoints() > points) {
			return this;
		}

		var stages = new HashSet<>(archiveStages);
		var unlocked = new HashSet<>(blueprints);
		stages.add(stage.id());
		unlocked.addAll(stage.blueprints());
		return new FacilityResearch(points - stage.requiredPoints(), stages, unlocked);
	}
}
