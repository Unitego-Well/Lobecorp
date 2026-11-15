package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.api.DangerLevel;

import java.util.Map;
import java.util.Optional;

public interface EntityDangerLevels {
	Map<Identifier, DangerLevel> DECLARATIONS = Map.of(
			AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.getId(), DangerLevel.WAW);

	static Optional<DangerLevel> get(EntityType<?> type) {
		return Optional.ofNullable(DECLARATIONS.get(BuiltInRegistries.ENTITY_TYPE.getKey(type)));
	}
}
