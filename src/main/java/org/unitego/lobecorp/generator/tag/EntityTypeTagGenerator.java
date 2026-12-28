package org.unitego.lobecorp.generator.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.tag.LcEntityTypeTags;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;

import java.util.concurrent.CompletableFuture;

public class EntityTypeTagGenerator extends EntityTypeTagsProvider {
	public EntityTypeTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(output, lookupProvider, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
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

	}
}
