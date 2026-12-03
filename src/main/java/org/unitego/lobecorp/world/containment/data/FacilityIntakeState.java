package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.Optional;
import java.util.UUID;

public final class FacilityIntakeState {
	public static final Codec<FacilityIntakeState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Visit.CODEC.optionalFieldOf("visit").forGetter(FacilityIntakeState::visit),
			UUIDUtil.CODEC.optionalFieldOf("active_archive").forGetter(FacilityIntakeState::activeArchive)
	).apply(instance, FacilityIntakeState::new));

	private final Optional<Visit> visit;
	private final Optional<UUID> activeArchive;

	public FacilityIntakeState(Optional<Visit> visit, Optional<UUID> activeArchive) {
		this.visit = visit;
		this.activeArchive = activeArchive;
	}

	public static FacilityIntakeState empty() {
		return new FacilityIntakeState(Optional.empty(), Optional.empty());
	}

	public Optional<Visit> visit() {
		return visit;
	}

	public Optional<UUID> activeArchive() {
		return activeArchive;
	}

	public static final class Visit {
		private static final Codec<Visit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Visit::id),
				UUIDUtil.CODEC.fieldOf("unit").forGetter(Visit::unit),
				ResourceKey.codec(LcRegistrieKeys.ABNORMALITY).fieldOf("definition").forGetter(Visit::definition)
		).apply(instance, Visit::new));

		private final UUID id;
		private final UUID unit;
		private final ResourceKey<AbnormalityDefinition> definition;

		public Visit(UUID id, UUID unit, ResourceKey<AbnormalityDefinition> definition) {
			this.id = id;
			this.unit = unit;
			this.definition = definition;
		}

		public UUID id() { return id; }
		public UUID unit() { return unit; }
		public ResourceKey<AbnormalityDefinition> definition() { return definition; }
	}
}
