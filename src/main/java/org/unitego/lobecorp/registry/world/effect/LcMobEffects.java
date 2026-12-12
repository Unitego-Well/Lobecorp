package org.unitego.lobecorp.registry.world.effect;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.effect.BasicMobEffect;
import org.unitego.lobecorp.world.effect.StunMobEffect;

import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

public interface LcMobEffects {
	DeferredRegister<MobEffect> REGISTER = Lobecorp.register(BuiltInRegistries.MOB_EFFECT);
	/// 标记使伤害处理前的受伤倍率增加 50%，不随效果等级叠加。
	double MARK_DAMAGE_MULTIPLIER = 0.5;
	/// 减伤效果将既有受伤倍率乘以 50%。
	double REDUCTION_DAMAGE_MULTIPLIER = -0.5;

	DeferredHolder<MobEffect, StunMobEffect> STUN = register("stun", "Stun", "眩晕", MobEffectCategory.HARMFUL, 0xFFFFFF,
			StunMobEffect::new, s -> s
					.addAttributeModifier(Attributes.MOVEMENT_SPEED, Lobecorp.id("effect.stun_movement_speed"),
							Operation.ADD_MULTIPLIED_TOTAL, amplifier -> Math.max(-1.0, -0.5 * (amplifier + 1)))
					.addAttributeModifier(Attributes.ATTACK_SPEED, Lobecorp.id("effect.stun_attack_speed"),
							Operation.ADD_MULTIPLIED_TOTAL, StunMobEffect::speedModifier)
					.addAttributeModifier(LcAttributes.ENTITY_SKILL_COOLDOWN_SPEED, Lobecorp.id("effect.stun_cooldown_speed"),
							Operation.ADD_MULTIPLIED_TOTAL, StunMobEffect::speedModifier));

	DeferredHolder<MobEffect, BasicMobEffect> HATRED_MARK = register("hatred_mark", "Hatred Mark", "憎恶标记", MobEffectCategory.HARMFUL, 0xFF69B4, effect -> effect
			.addAttributeModifier(LcAttributes.DAMAGE_TAKEN_MULTIPLIER, Lobecorp.id("effect.hatred_mark_damage_taken"),
					Operation.ADD_MULTIPLIED_TOTAL, _ -> MARK_DAMAGE_MULTIPLIER));

	DeferredHolder<MobEffect, BasicMobEffect> QUEEN_DAMAGE_REDUCTION = register("queen_damage_reduction", "Damage Reduction", "减伤",
			MobEffectCategory.BENEFICIAL, 0xFF69B4, effect -> effect
					.addAttributeModifier(LcAttributes.DAMAGE_TAKEN_MULTIPLIER, Lobecorp.id("effect.queen_damage_reduction"),
							Operation.ADD_MULTIPLIED_TOTAL, _ -> REDUCTION_DAMAGE_MULTIPLIER));

	DeferredHolder<MobEffect, BasicMobEffect> PHYSICS_ABSORPTION_SHIELD = register(
			"physics_absorption_shield", "Physical Shield", "物理护盾", MobEffectCategory.BENEFICIAL, 0xFF5555, UnaryOperator.identity());
	DeferredHolder<MobEffect, BasicMobEffect> SPIRIT_ABSORPTION_SHIELD = register(
			"spirit_absorption_shield", "Spirit Shield", "精神护盾", MobEffectCategory.BENEFICIAL, 0xFFFFFF, UnaryOperator.identity());
	DeferredHolder<MobEffect, BasicMobEffect> EROSION_ABSORPTION_SHIELD = register(
			"erosion_absorption_shield", "Erosion Shield", "侵蚀护盾", MobEffectCategory.BENEFICIAL, 0xAA55AA, UnaryOperator.identity());
	DeferredHolder<MobEffect, BasicMobEffect> SOUL_ABSORPTION_SHIELD = register(
			"soul_absorption_shield", "Soul Shield", "灵魂护盾", MobEffectCategory.BENEFICIAL, 0x55FFFF, UnaryOperator.identity());

	DeferredHolder<MobEffect, BasicMobEffect> SKIN_PROPHECY = register("skin_prophecy", "Skin Prophecy", "人皮启示录",
			MobEffectCategory.NEUTRAL, 0xA57565, effect -> effect
					.addAttributeModifier(LcAttributes.MAX_RATIONALITY, Lobecorp.id("effect.skin_prophecy_rationality"),
							Operation.ADD_VALUE, _ -> 10)
					.addAttributeModifier(LcAttributes.SPIRIT_VULNERABLE, Lobecorp.id("effect.skin_prophecy_spirit"),
							Operation.ADD_VALUE, _ -> 0.25));
	DeferredHolder<MobEffect, BasicMobEffect> MUST_BE_HAPPY = register("must_be_happy", "You Must Be Happy", "你必须要幸福",
			MobEffectCategory.BENEFICIAL, 0xF5D76E, effect -> effect
					.addAttributeModifier(Attributes.MAX_HEALTH, Lobecorp.id("effect.must_be_happy_health"), Operation.ADD_VALUE, _ -> 4)
					.addAttributeModifier(LcAttributes.MAX_RATIONALITY, Lobecorp.id("effect.must_be_happy_rationality"),
							Operation.ADD_VALUE, _ -> 4));
	DeferredHolder<MobEffect, BasicMobEffect> HAPPINESS_EXHAUSTION = register("happiness_exhaustion", "Happiness Exhaustion", "幸福透支",
			MobEffectCategory.HARMFUL, 0x8C7759, effect -> effect
					.addAttributeModifier(LcAttributes.MAX_RATIONALITY, Lobecorp.id("effect.happiness_exhaustion_rationality"),
							Operation.ADD_VALUE, _ -> -4));
	DeferredHolder<MobEffect, BasicMobEffect> BEHAVIOR_ADJUSTMENT = register("behavior_adjustment", "Behavior Adjustment", "行为矫正",
			MobEffectCategory.BENEFICIAL, 0x78A8C8, effect -> effect
					.addAttributeModifier(Attributes.MOVEMENT_SPEED, Lobecorp.id("effect.behavior_adjustment_movement"),
							Operation.ADD_MULTIPLIED_TOTAL, _ -> 0.15)
					.addAttributeModifier(Attributes.ATTACK_SPEED, Lobecorp.id("effect.behavior_adjustment_attack"),
							Operation.ADD_MULTIPLIED_TOTAL, _ -> 0.15));

	private static <T extends MobEffect> DeferredHolder<MobEffect, T> register(
			String id, String en, String zh,
			MobEffectCategory category, int color,
			BiFunction<MobEffectCategory, Integer, T> function, UnaryOperator<MobEffect> unaryOperator
	) {
		DeferredHolder<MobEffect, T> holder = REGISTER.register(id, () -> (T) unaryOperator.apply(function.apply(category, color)));
		LangHandler.creates(REGISTER, en, zh, (langSet, txt) -> langSet.mobEffectText(holder, txt));
		return holder;
	}

	private static DeferredHolder<MobEffect, BasicMobEffect> register(
			String id, String en, String zh,
			MobEffectCategory category, int color,
			UnaryOperator<MobEffect> unaryOperator
	) {
		return register(id, en, zh, category, color, BasicMobEffect::new, unaryOperator);
	}

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
	}
}
