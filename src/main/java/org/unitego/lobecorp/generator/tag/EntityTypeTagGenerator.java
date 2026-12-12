package org.unitego.lobecorp.generator.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.registry.world.tag.LcEntityTypeTags;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

import java.util.concurrent.CompletableFuture;

public class EntityTypeTagGenerator extends EntityTypeTagsProvider {
	public EntityTypeTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(output, lookupProvider, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		tag(LcEntityTypeTags.ORDEAL_AMBER);
		tag(LcEntityTypeTags.ORDEAL_CRIMSON);
		tag(LcEntityTypeTags.ORDEAL_GREEN);
		tag(LcEntityTypeTags.ORDEAL_INDIGO)
				.add(OrdealEntityTypes.SWEEPER.get());
		tag(LcEntityTypeTags.ORDEAL_VIOLET)
				.add(OrdealEntityTypes.FRUIT_OF_UNDERSTANDING.get(), OrdealEntityTypes.GRANT_US_LOVE.get());
		tag(LcEntityTypeTags.ORDEAL_WHITE);
		var abnormalityTag = tag(LcEntityTypeTags.ABNORMALITIE)
				.add(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get(), AbnormalitieEntityTypes.TRAINING_RABBITS.get());
		var bossTag = tag(LcEntityTypeTags.BOSS).add(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get());
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			var holder = AbnormalitieEntityTypes.CATALOG_STAND_INS.get(entry.id());
			if (holder != null) {
				abnormalityTag.add(holder.get());
				if (entry.kind() == AbnormalityCatalog.Kind.BOSS) {
					bossTag.add(holder.get());
				}
			}
		}

		tag(LcEntityTypeTags.ORDEAL).addTags(
				LcEntityTypeTags.ORDEAL_AMBER,
				LcEntityTypeTags.ORDEAL_CRIMSON,
				LcEntityTypeTags.ORDEAL_GREEN,
				LcEntityTypeTags.ORDEAL_INDIGO,
				LcEntityTypeTags.ORDEAL_VIOLET,
				LcEntityTypeTags.ORDEAL_WHITE);
	}
}
