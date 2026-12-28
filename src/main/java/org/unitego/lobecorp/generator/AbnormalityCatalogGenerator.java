package org.unitego.lobecorp.generator;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.world.containment.AbnormalityCatalogEntries;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class AbnormalityCatalogGenerator implements DataProvider {
	private final Path output;

	public AbnormalityCatalogGenerator(PackOutput packOutput) {
		output = packOutput.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(CatalogTypes.ID)
				.resolve("catalog/abnormalities.json");
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cachedOutput) {
		var catalog = AbnormalityCatalog.defined();
		var ids = catalog.entries().stream().map(AbnormalityCatalog.Entry::id).collect(Collectors.toSet());
		var validation = catalog.validateStructure(ids);
		if (!validation.valid()) {
			throw new IllegalStateException("Invalid abnormality definitions: " + validation);
		}
		return DataProvider.saveStable(cachedOutput, AbnormalityCatalogEntries.createJson(), output);
	}

	@Override
	public String getName() {
		return "Abnormality catalog";
	}
}
