package org.unitego.lobecorp.registry.world.entity;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public interface EntityDangerLevels {
	Map<DeferredHolder<EntityType<?>, ? extends EntityType<?>>, DangerLevel> DECLARATIONS = buildDeclarations();

	private static Map<DeferredHolder<EntityType<?>, ? extends EntityType<?>>, DangerLevel> buildDeclarations() {
		var declarations = new LinkedHashMap<DeferredHolder<EntityType<?>, ? extends EntityType<?>>, DangerLevel>();
		declarations.put(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED, DangerLevel.WAW);
		declarations.put(AbnormalitieEntityTypes.TRAINING_RABBITS, DangerLevel.TETH);
		declarations.put(OrdealEntityTypes.FRUIT_OF_UNDERSTANDING, DangerLevel.TETH);
		declarations.put(OrdealEntityTypes.GRANT_US_LOVE, DangerLevel.HE);
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			var holder = AbnormalitieEntityTypes.CATALOG_STAND_INS.get(entry.id());
			if (holder != null) {
				declarations.put(holder, entry.dangerLevel());
			}
		}
		return Collections.unmodifiableMap(declarations);
	}

	static Optional<DangerLevel> get(EntityType<?> type) {
		for (var declaration : DECLARATIONS.entrySet()) {
			if (declaration.getKey().get() == type) {
				return Optional.of(declaration.getValue());
			}
		}

		return Optional.empty();
	}
}
