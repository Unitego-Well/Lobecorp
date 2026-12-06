package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems.Suit;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;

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
		var blueprint = definition.blueprints().get(id);
		if (blueprint == null || blueprint.output() instanceof EgoArmorItem) {
			return false;
		}

		if (blueprints.contains(id)) {
			return true;
		}

		if (!(blueprint.output() instanceof EgoArmorSuitItem item) || !definition.equipment().armorSuits().contains(id)) {
			return false;
		}

		if (item.spec().synergySuit() instanceof Suit suit
				&& suit.legacyPieces().stream().anyMatch(piece -> blueprints.contains(piece.getId()))) {
			return true;
		}

		return definition.researchStages().stream()
				.anyMatch(stage -> archiveStages.contains(stage.id()) && stage.blueprints().contains(id));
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
