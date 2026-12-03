package org.unitego.lobecorp.registry.world.containment;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;

import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class LcAbnormalities {
	private static final DeferredRegister<AbnormalityDefinition> REGISTER = Lobecorp.register(LcRegistries.ABNORMALITY);

	public static void init(IEventBus eventBus) {
		REGISTER.register(eventBus);
	}

	public static <T extends AbnormalityDefinition> DeferredHolder<AbnormalityDefinition, T> register(
			String name, Supplier<T> factory) {
		return REGISTER.register(name, factory);
	}

	public static Optional<ResourceKey<AbnormalityDefinition>> findByEntityType(EntityType<?> type) {
		if (!(AbnormalitieEntityTypes.TRAINING_RABBITS.isBound() && type == AbnormalitieEntityTypes.TRAINING_RABBITS.get())
				&& !(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.isBound() && type == AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get())) {
			return Optional.empty();
		}
		return LcRegistries.ABNORMALITY.entrySet().stream()
				.filter(entry -> entry.getValue().entityType().map(Supplier::get).orElse(null) == type)
				.map(Map.Entry::getKey)
				.reduce((first, second) -> {
					throw new IllegalStateException("Multiple abnormality definitions for entity type: " + type);
				});
	}

	public static List<ResourceKey<AbnormalityDefinition>> definitionKeys() {
		return LcRegistries.ABNORMALITY.entrySet().stream().map(Map.Entry::getKey).toList();
	}
}
