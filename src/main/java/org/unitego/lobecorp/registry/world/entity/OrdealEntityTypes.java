package org.unitego.lobecorp.registry.world.entity;

import java.util.Objects;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import org.unitego.containment.Sweeper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;


public interface OrdealEntityTypes {
	DeferredHolder<EntityType<?>, EntityType<Sweeper>> SWEEPER = DeferredHolder.create(
			Registries.ENTITY_TYPE, Identifier.parse("containment:sweeper"));

	static Sweeper createSweeper(Level level) {
		return Objects.requireNonNull(SWEEPER.get().create(level, EntitySpawnReason.COMMAND));
	}
}
