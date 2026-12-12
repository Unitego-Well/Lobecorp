package org.unitego.lobecorp.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.registry.translation.QueenOfHatredCalloutTranslationKeys;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

@NullMarked
public class QueenOfHatredCalloutGenerator implements DataProvider {
	private final Path output;

	public QueenOfHatredCalloutGenerator(PackOutput packOutput) {
		var file = TheQueenOfHatredCallouts.POOLS_FILE;
		output = packOutput.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(file.getNamespace()).resolve(file.getPath());
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cachedOutput) {
		var data = new JsonObject();
		for (var event : CalloutEvent.values()) {
			var pool = new JsonArray();
			QueenOfHatredCalloutTranslationKeys.BY_EVENT.get(event).forEach(pool::add);
			data.add(event.serializedName(), pool);
		}

		return DataProvider.saveStable(cachedOutput, data, output);
	}

	@Override
	public String getName() {
		return "Queen of Hatred callouts";
	}
}
