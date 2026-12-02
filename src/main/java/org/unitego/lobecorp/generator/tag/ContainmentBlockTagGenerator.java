package org.unitego.lobecorp.generator.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.block.LcBlocks;

import java.util.concurrent.CompletableFuture;

public class ContainmentBlockTagGenerator extends TagsProvider<Block> {
	public ContainmentBlockTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
		super(output, Registries.BLOCK, lookup, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LcBlocks.CONTAINMENT_CORE.getKey(), LcBlocks.AIRTIGHT_DOOR.getKey());
		tag(BlockTags.DOORS).add(LcBlocks.AIRTIGHT_DOOR.getKey());
	}

	private TagAppender<ResourceKey<Block>, Block> tag(TagKey<Block> key) {
		return TagAppender.forBuilder(getOrCreateRawBuilder(key));
	}
}
