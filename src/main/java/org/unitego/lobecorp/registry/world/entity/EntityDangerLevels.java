package org.unitego.lobecorp.registry.world.entity;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.api.DangerLevel;

import java.util.Map;
import java.util.Optional;

public interface EntityDangerLevels {
	Map<DeferredHolder<EntityType<?>, ? extends EntityType<?>>, DangerLevel> DECLARATIONS = Map.of(
			AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED, DangerLevel.WAW,
			AbnormalitieEntityTypes.TRAINING_RABBITS, DangerLevel.TETH,
			OrdealEntityTypes.FRUIT_OF_UNDERSTANDING, DangerLevel.TETH,
			OrdealEntityTypes.GRANT_US_LOVE, DangerLevel.HE);

	static Optional<DangerLevel> get(EntityType<?> type) {
		for (var declaration : DECLARATIONS.entrySet()) {
			if (declaration.getKey().get() == type) {
				return Optional.of(declaration.getValue());
			}
		}

		return Optional.empty();
	}
}
