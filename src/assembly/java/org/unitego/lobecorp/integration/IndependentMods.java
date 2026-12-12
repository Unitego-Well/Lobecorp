package org.unitego.lobecorp.integration;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.Blueprint;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition.Ingredient;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.FacilityResearch;
import org.unitego.seedoflight.api.combat.EquipmentDamageEvent;
import org.unitego.seedoflight.api.containment.QueryBlueprintsEvent;
import org.unitego.seedoflight.api.containment.WorkCompletedEvent;
import org.unitego.seedoflight.api.containment.WorkContext;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public final class IndependentMods extends ModContributions {
	@SubscribeEvent
	public static void setup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> new IndependentMods().install());
	}

	@Override
	public void reward(ServerLevel level, LivingEntity worker, UUID supervisor, Identifier species,
	                   WorkType type, int positive, int boxes, Consumer<ItemStack> output) {
		var workType = Lobecorp.id(type.name().toLowerCase(Locale.ROOT));
		WorkCompletedEvent.post(new WorkContext(level, worker, supervisor, species, workType, positive, boxes), output);
	}

	@Override
	public Map<Identifier, Blueprint> recipes(ServerLevel level, Identifier species, AbnormalityDefinition definition,
	                                         FacilityResearch research) {
		var unlocked = new LinkedHashMap<Identifier, Blueprint>();
		QueryBlueprintsEvent.lookup(level.getServer(), species).forEach((id, recipe) -> {
			if (!recipe.stage().map(research.archiveStages()::contains).orElseGet(() ->
					research.blueprints().contains(id) || research.canManufacture(definition, id))) return;
			var ingredients = recipe.ingredients().stream().map(material -> new Ingredient(
					() -> BuiltInRegistries.ITEM.getOptional(material.item()).orElseThrow(), material.count())).toList();
			unlocked.put(id, new Blueprint(recipe.energy(), ingredients,
					() -> BuiltInRegistries.ITEM.getOptional(recipe.output()).orElseThrow()));
		});
		return unlocked;
	}

	@Override
	public float equipmentDamage(LivingEntity wearer, ItemStack weapon, float amount) {
		return EquipmentDamageEvent.apply(wearer, weapon, amount);
	}
}
