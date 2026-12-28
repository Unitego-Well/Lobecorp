package org.unitego.lobecorp.generator.tag;

import net.minecraft.resources.Identifier;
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

import java.util.concurrent.CompletableFuture;

public class ContainmentBlockTagGenerator extends TagsProvider<Block> {
	public ContainmentBlockTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
		super(output, Registries.BLOCK, lookup, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block("containment_core"), block("airtight_door"),
				block("heavy_blast_door"), block("qliphoth_energy_gate"), block("custom_door_node"),
				block("containment_gate_part"),
				block("qliphoth_suppressor"), block("blast_observation_window"),
				block("containment_alarm_lamp"), block("special_archive_terminal"));
		tag(BlockTags.DOORS).add(block("airtight_door"), block("heavy_blast_door"),
				block("qliphoth_energy_gate"), block("custom_door_node"));
	}

	private TagAppender<ResourceKey<Block>, Block> tag(TagKey<Block> key) {
		return TagAppender.forBuilder(getOrCreateRawBuilder(key));
	}

	private static ResourceKey<Block> block(String path) {
		return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("containment", path));
	}
}
