package org.unitego.lobecorp.registry.world.effect;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.effect.BasicMobEffect;
import org.unitego.lobecorp.world.effect.RedEyesHuntingEffect;

import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

public interface EgoEquipmentEffects {
	DeferredRegister<MobEffect> REGISTER = DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, Lobecorp.NAMESPACE);
	DeferredHolder<MobEffect, MobEffect> FROST_SLOW = register("ego_frost_slow", "Frost Splinter", "霜之碎片·减速", false,
			b -> b.addAttributeModifier(Attributes.MOVEMENT_SPEED, Lobecorp.id("ego_frost"), -.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	DeferredHolder<MobEffect, MobEffect> RED_EYES_SPEED = register("ego_red_eyes_speed", "Red Eyes", "赤瞳·追猎", true,
			b -> b.addAttributeModifier(Attributes.MOVEMENT_SPEED, Lobecorp.id("ego_red_eyes"), .0025, AttributeModifier.Operation.ADD_VALUE));
	DeferredHolder<MobEffect, MobEffect> FRAGMENTS_SPIRIT = register("ego_fragments_spirit", "Fragments", "彼方的裂片·精神增幅", true,
			b -> b.addAttributeModifier(LcAttributes.MAX_RATIONALITY, Lobecorp.id("ego_fragments"), .4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	DeferredHolder<MobEffect, MobEffect> GOLD_RUSH_POWER = register("ego_gold_rush_power", "Gold Rush", "闪金冲锋·力量", true,
			b -> b.addAttributeModifier(Attributes.ATTACK_DAMAGE, Lobecorp.id("ego_gold_rush"), 5, AttributeModifier.Operation.ADD_VALUE));
	DeferredHolder<MobEffect, MobEffect> GOLD_RUSH_COST = register("ego_gold_rush_cost", "Gold Rush Cost", "闪金冲锋·代价", false,
			b -> b.addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, Lobecorp.id("ego_gold_rush_cost"), -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
					.addAttributeModifier(Attributes.ATTACK_KNOCKBACK, Lobecorp.id("ego_gold_rush_cost"), -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	DeferredHolder<MobEffect, MobEffect> SMILE_REWARD = register("ego_smile_reward", "Smile", "笑靥·收获", true,
			b -> b.addAttributeModifier(Attributes.MAX_HEALTH, Lobecorp.id("ego_smile"), AttributeModifier.Operation.ADD_VALUE, level -> 3.0 * (level + 1))
					.addAttributeModifier(Attributes.MOVEMENT_SPEED, Lobecorp.id("ego_smile"), AttributeModifier.Operation.ADD_VALUE, level -> .003 * (level + 1))
					.addAttributeModifier(Attributes.ATTACK_SPEED, Lobecorp.id("ego_smile"), AttributeModifier.Operation.ADD_VALUE, level -> .03 * (level + 1))
					.addAttributeModifier(NeoForgeMod.SWIM_SPEED, Lobecorp.id("ego_smile"), AttributeModifier.Operation.ADD_VALUE, level -> .03 * (level + 1)));

	DeferredHolder<MobEffect, MobEffect> RED_EYES_HUNTING = register("ego_red_eyes_hunting", "Red Eyes Hunting", "赤瞳·狩猎", true,
			RedEyesHuntingEffect::new, b -> b
					.addAttributeModifier(Attributes.ATTACK_SPEED, Lobecorp.id("ego_red_eyes_hunting"), .3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
					.addAttributeModifier(Attributes.ATTACK_DAMAGE, Lobecorp.id("ego_red_eyes_hunting"), .25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

	private static DeferredHolder<MobEffect, MobEffect> register(String id, String en, String zh, boolean positive, UnaryOperator<MobEffect> configure) {
		return register(id, en, zh, positive, BasicMobEffect::new, configure);
	}

	private static DeferredHolder<MobEffect, MobEffect> register(String id, String en, String zh, boolean positive,
	                                                             BiFunction<MobEffectCategory, Integer, MobEffect> factory,
	                                                             UnaryOperator<MobEffect> configure) {
		var holder = REGISTER.register(id, () -> configure.apply(factory.apply(positive ? MobEffectCategory.BENEFICIAL : MobEffectCategory.HARMFUL, 0xAD4A5D)));
		LangHandler.creates(REGISTER, en, zh, (set, text) -> set.mobEffectText(holder, text));
		return holder;
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
