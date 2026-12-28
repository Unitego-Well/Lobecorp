package org.unitego.lobecorp.generator;

import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.resources.Identifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class LcRecipeGenerator extends RecipeProvider {
	private LcRecipeGenerator(HolderLookup.Provider registries, RecipeOutput output) {
		super(registries, output);
	}

	@Override
	protected void buildRecipes() {
		var traceCarrier = DeferredItem.createItem(Identifier.parse("containment:anomaly_trace_carrier"));
		var echoShard = Ingredient.of(DeferredItem.createItem(Identifier.parse("containment:echo_shard")).get());
		var recipe = new ShapelessRecipe(new Recipe.CommonInfo(true),
				new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
				new ItemStackTemplate(traceCarrier.get()), List.of(Ingredient.of(Items.PAPER), echoShard, echoShard));
		output.accept(ResourceKey.create(Registries.RECIPE, traceCarrier.getId()), recipe, null);
	}

	public static final class Runner extends RecipeProvider.Runner {
		public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
			return new LcRecipeGenerator(registries, output);
		}

		@Override
		public String getName() {
			return "Lobecorp recipes";
		}
	}
}
