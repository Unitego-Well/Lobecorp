package org.unitego.lobecorp.registry.world.containment;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class LcAbnormalities {
	private static final DeferredRegister<AbnormalityDefinition> REGISTER = DeferredRegister.create(LcRegistries.ABNORMALITY, CatalogTypes.ID);

	public static void init(IEventBus eventBus) {
		var catalog = AbnormalityCatalog.builtIn();
		requireValid(catalog.validateStructure(catalogKeys(catalog)));
		catalog.entries().forEach(entry -> register(entry.id(), entry::definition));
		REGISTER.register(eventBus);
		eventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> requireValid(NativeIndex.VALIDATED)));
	}

	private static Set<String> catalogKeys(AbnormalityCatalog catalog) {
		return catalog.entries().stream().map(AbnormalityCatalog.Entry::id).collect(Collectors.toSet());
	}

	private static final class NativeIndex {
		private static final AbnormalityCatalog.Validation VALIDATED = load();

		private static AbnormalityCatalog.Validation load() {
			var catalog = AbnormalityCatalog.builtIn();
			return catalog.validate(catalogKeys(catalog));
		}
	}

	private static void requireValid(AbnormalityCatalog.Validation validation) {
		if (!validation.valid()) {
			throw new IllegalStateException("Invalid built-in abnormality catalog: " + validation);
		}
	}

	public static <T extends AbnormalityDefinition> DeferredHolder<AbnormalityDefinition, T> register(
			String name, Supplier<T> factory) {
		return REGISTER.register(name, factory);
	}

	public static Optional<ResourceKey<AbnormalityDefinition>> findByEntityType(EntityType<?> type) {
		var validation = NativeIndex.VALIDATED;
		requireValid(validation);
		return Optional.ofNullable(validation.nativeIndex().get(type));
	}

	public static List<ResourceKey<AbnormalityDefinition>> definitionKeys() {
		return LcRegistries.ABNORMALITY.entrySet().stream().map(Map.Entry::getKey).toList();
	}
}
