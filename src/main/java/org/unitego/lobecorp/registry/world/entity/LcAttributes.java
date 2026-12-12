package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BooleanAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.attribute.BasicAttribute;
import org.unitego.lobecorp.world.entity.attribute.MaxAttribute;
import org.unitego.lobecorp.world.entity.attribute.MinAttribute;

import java.util.function.Consumer;
import java.util.function.Function;

public interface LcAttributes {
	DeferredRegister<Attribute> REGISTER = Lobecorp.register(BuiltInRegistries.ATTRIBUTE);

	double LC_DAMAGE_ATTRIBUTE_LIMIT = 1024.0;
	double DEFAULT_RESOURCE_MAXIMUM = 20.0;

	DeferredHolder<Attribute, RangedAttribute> ATTACK_DAMAGE_MAIN_HAND = registerRanged(
			"attack_damage_main_hand", "Main Hand Attack Damage", "主手攻击伤害", 0.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT,
			attribute -> attribute.setSyncable(true).setSentiment(Attribute.Sentiment.POSITIVE));
	DeferredHolder<Attribute, RangedAttribute> ATTACK_DAMAGE_OFF_HAND = registerRanged(
			"attack_damage_off_hand", "Off Hand Attack Damage", "副手攻击伤害", 0.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT,
			attribute -> attribute.setSyncable(true).setSentiment(Attribute.Sentiment.POSITIVE));
	DeferredHolder<Attribute, RangedAttribute> ATTACK_SPEED_MAIN_HAND = registerRanged(
			"attack_speed_main_hand", "Main Hand Attack Speed", "主手攻击速度", 0.0, -1024.0, 1024.0,
			attribute -> attribute.setSyncable(true).setSentiment(Attribute.Sentiment.POSITIVE));
	DeferredHolder<Attribute, RangedAttribute> ATTACK_SPEED_OFF_HAND = registerRanged(
			"attack_speed_off_hand", "Off Hand Attack Speed", "副手攻击速度", 0.0, -1024.0, 1024.0,
			attribute -> attribute.setSyncable(true).setSentiment(Attribute.Sentiment.POSITIVE));

	DeferredHolder<Attribute, RangedAttribute> PHYSICS_VULNERABLE = registerRanged(
			"physics_vulnerable", "Physical Damage Multiplier", "物理承伤系数", 1.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> SPIRIT_VULNERABLE = registerRanged(
			"spirit_vulnerable", "Spirit Damage Multiplier", "精神承伤系数", 1.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> EROSION_VULNERABLE = registerRanged(
			"erosion_vulnerable", "Erosion Damage Multiplier", "侵蚀承伤系数", 1.5, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> THE_SOUL_VULNERABLE = registerRanged(
			"the_soul_vulnerable", "Soul Damage Multiplier", "灵魂承伤系数", 2.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> PHYSICS_DEFENSE = registerRanged(
			"physics_defense", "Physical Defense", "物理防御", 0.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> SPIRIT_DEFENSE = registerRanged(
			"spirit_defense", "Spirit Defense", "精神防御", 0.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> EROSION_DEFENSE = registerRanged(
			"erosion_defense", "Erosion Defense", "侵蚀防御", 0.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> THE_SOUL_DEFENSE = registerRanged(
			"the_soul_defense", "Soul Defense", "灵魂防御", 0.0, -LC_DAMAGE_ATTRIBUTE_LIMIT, LC_DAMAGE_ATTRIBUTE_LIMIT, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> MAX_RATIONALITY = registerMin(
			"max_rationality", "Maximum Rationality", "精神值上限", DEFAULT_RESOURCE_MAXIMUM, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> MAX_THE_SOUL = registerMin(
			"max_the_soul", "Maximum Soul", "灵魂值上限", DEFAULT_RESOURCE_MAXIMUM, 0.0, attribute -> attribute.setSyncable(true));

	DeferredHolder<Attribute, RangedAttribute> ENTITY_SKILL_COOLDOWN_MULTIPLIER = registerRanged(
			"entity_skill_cooldown_multiplier", 1.0, 0.0, 1024.0, attribute -> attribute.setSyncable(true));

	/// 每 tick 推进的技能冷却 tick 数；1 为正常速度，0 暂停，实体须显式持有该属性。
	DeferredHolder<Attribute, RangedAttribute> ENTITY_SKILL_COOLDOWN_SPEED = registerRanged(
			"entity_skill_cooldown_speed", "Entity Skill Cooldown Speed", "实体技能冷却速度", 1.0, 0.0, 1024.0, attribute -> attribute.setSyncable(true));

	DeferredHolder<Attribute, RangedAttribute> DAMAGE_TAKEN_MULTIPLIER = registerRanged(
			"damage_taken_multiplier", 1.0, 0.0, 1024.0, attribute -> attribute.setSyncable(true));

	DeferredHolder<Attribute, MinAttribute> RATIONALITY_RECOVERY_AMOUNT = registerMin(
			"rationality_recovery_amount", "Rationality Recovery Amount", "精神恢复量", 1.0, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> RATIONALITY_RECOVERY_INTERVAL = registerMin(
			"rationality_recovery_interval", "Rationality Recovery Interval", "精神恢复间隔（秒）", 0.5, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> RATIONALITY_RECOVERY_DELAY = registerMin(
			"rationality_recovery_delay", "Rationality Recovery Delay", "精神受损暂停（秒）", 10.0, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> SOUL_RECOVERY_AMOUNT = registerMin(
			"soul_recovery_amount", "Soul Recovery Amount", "灵魂恢复量", 1.0, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> SOUL_RECOVERY_INTERVAL = registerMin(
			"soul_recovery_interval", "Soul Recovery Interval", "灵魂恢复间隔（秒）", 0.5, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, MinAttribute> SOUL_RECOVERY_DELAY = registerMin(
			"soul_recovery_delay", "Soul Recovery Delay", "灵魂受损暂停（秒）", 10.0, 0.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> FORTITUDE_POINTS = registerRanged(
			"fortitude_points", "Fortitude Points", "勇气点数", 0.0, -1024.0, 1024.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> PRUDENCE_POINTS = registerRanged(
			"prudence_points", "Prudence Points", "谨慎点数", 0.0, -1024.0, 1024.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> TEMPERANCE_POINTS = registerRanged(
			"temperance_points", "Temperance Points", "自律点数", 0.0, -1024.0, 1024.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> JUSTICE_POINTS = registerRanged(
			"justice_points", "Justice Points", "正义点数", 0.0, -1024.0, 1024.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> WORK_SUCCESS_RATE = registerRanged(
			"work_success_rate", "Work Success Rate", "工作成功率", 0.0, -1024.0, 1024.0, attribute -> attribute.setSyncable(true));
	DeferredHolder<Attribute, RangedAttribute> WORK_SPEED = registerRanged(
			"work_speed", "Work Speed", "工作速度", 0.0, -1024.0, 1024.0, attribute -> attribute.setSyncable(true));

	static <T extends Attribute> @NonNull DeferredHolder<Attribute, T> register(
			String id, Function<String, T> factory, Consumer<T> configurator
	) {
		return REGISTER.register(id, () -> {
			T attribute = factory.apply(descriptionId(id));
			configurator.accept(attribute);
			return attribute;
		});
	}

	static @NonNull DeferredHolder<Attribute, BasicAttribute> registerBasic(
			String id, double defaultValue, Consumer<BasicAttribute> configurator
	) {
		return register(id, descriptionId -> new BasicAttribute(descriptionId, defaultValue), configurator);
	}

	static @NonNull DeferredHolder<Attribute, MinAttribute> registerMin(
			String id, double defaultValue, double minValue, Consumer<MinAttribute> configurator
	) {
		return register(id, descriptionId -> new MinAttribute(descriptionId, defaultValue, minValue), configurator);
	}

	static @NonNull DeferredHolder<Attribute, MaxAttribute> registerMax(
			String id, double defaultValue, double maxValue, Consumer<MaxAttribute> configurator
	) {
		return register(id, descriptionId -> new MaxAttribute(descriptionId, defaultValue, maxValue), configurator);
	}

	static @NonNull DeferredHolder<Attribute, RangedAttribute> registerRanged(
			String id, double defaultValue, double minValue, double maxValue, Consumer<RangedAttribute> configurator
	) {
		return register(id,
				descriptionId -> new RangedAttribute(descriptionId, defaultValue, minValue, maxValue), configurator);
	}

	static @NonNull DeferredHolder<Attribute, BooleanAttribute> registerBoolean(
			String id, boolean defaultValue, Consumer<BooleanAttribute> configurator
	) {
		return register(id, descriptionId -> new BooleanAttribute(descriptionId, defaultValue), configurator);
	}

	static @NonNull DeferredHolder<Attribute, MinAttribute> registerMin(
			String id, String enUs, String zhCn, double defaultValue, double minValue, Consumer<MinAttribute> configurator
	) {
		var holder = registerMin(id, defaultValue, minValue, configurator);
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.attributeText(holder, text));
		return holder;
	}

	static @NonNull DeferredHolder<Attribute, RangedAttribute> registerRanged(
			String id, String enUs, String zhCn, double defaultValue, double minValue, double maxValue, Consumer<RangedAttribute> configurator
	) {
		var holder = registerRanged(id, defaultValue, minValue, maxValue, configurator);
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.attributeText(holder, text));
		return holder;
	}

	private static String descriptionId(String id) {
		return "attribute.name." + Lobecorp.NAMESPACE + "." + id;
	}

	static void init(IEventBus eventBus) {
		REGISTER.register(eventBus);
	}
}
