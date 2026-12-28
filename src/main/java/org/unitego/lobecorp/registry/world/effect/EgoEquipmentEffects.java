package org.unitego.lobecorp.registry.world.effect;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;


public interface EgoEquipmentEffects {
	DeferredHolder<MobEffect, MobEffect> FROST_SLOW = effect("ego_frost_slow", "Frost Splinter", "霜之碎片·减速");
	DeferredHolder<MobEffect, MobEffect> RED_EYES_SPEED = effect("ego_red_eyes_speed", "Red Eyes", "赤瞳·追猎");
	DeferredHolder<MobEffect, MobEffect> FRAGMENTS_SPIRIT = effect("ego_fragments_spirit", "Fragments", "彼方的裂片·精神增幅");
	DeferredHolder<MobEffect, MobEffect> GOLD_RUSH_POWER = effect("ego_gold_rush_power", "Gold Rush", "闪金冲锋·力量");
	DeferredHolder<MobEffect, MobEffect> GOLD_RUSH_COST = effect("ego_gold_rush_cost", "Gold Rush Cost", "闪金冲锋·代价");
	DeferredHolder<MobEffect, MobEffect> SMILE_REWARD = effect("ego_smile_reward", "Smile", "笑靥·收获");
	DeferredHolder<MobEffect, MobEffect> RED_EYES_HUNTING = effect("ego_red_eyes_hunting", "Red Eyes Hunting", "赤瞳·狩猎");

	private static DeferredHolder<MobEffect, MobEffect> effect(String path, String english, String chinese) {
		var id = Identifier.fromNamespaceAndPath("ego_equipment", path);
		TranslationRegistry.register(id.toLanguageKey("effect"), english, chinese);
		return DeferredHolder.create(Registries.MOB_EFFECT, id);
	}

	static void init() {
	}
}
