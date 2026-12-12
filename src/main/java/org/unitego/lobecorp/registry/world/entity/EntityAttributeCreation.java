package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.world.entity.EntityCorpse;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.training_rabbits.TrainingRabbits;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.ordeal.violet.GrantUsLove;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillHolder;

import java.util.List;

public interface EntityAttributeCreation {
	static void registry(EntityAttributeCreationEvent event) {
		event.put(LcEntityTypes.FACILITY_EMPLOYEE.get(), FacilityEmployee.createMobAttributes()
				.add(Attributes.MOVEMENT_SPEED, 0.29).build());
		event.put(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get(), Mob.createMobAttributes().build());
		for (var holder : AbnormalitieEntityTypes.CATALOG_STAND_INS.values()) {
			event.put(holder.get(), Mob.createMobAttributes().build());
		}
		register(event, LcEntityTypes.ENTITY_CORPSE.get(), EntityCorpse.class, EntityCorpse.createAttributes());
		register(event, AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get(), TheQueenOfHatred.class, TheQueenOfHatred.createAttributes());
		register(event, OrdealEntityTypes.SWEEPER.get(), Sweeper.class, Sweeper.createAttributes());
		register(event, AbnormalitieEntityTypes.TRAINING_RABBITS.get(), TrainingRabbits.class, TrainingRabbits.createAttributes());
		register(event, OrdealEntityTypes.FRUIT_OF_UNDERSTANDING.get(), FruitOfUnderstanding.class, FruitOfUnderstanding.createAttributes());
		register(event, OrdealEntityTypes.GRANT_US_LOVE.get(), GrantUsLove.class, GrantUsLove.createAttributes());
	}

	/// 在 NeoForge 属性创建事件中补齐技能持有者属性，保留实体手动注册的值。
	private static <T extends LivingEntity> void register(EntityAttributeCreationEvent event, EntityType<T> type,
	                                                      Class<? super T> entityClass, AttributeSupplier.Builder attributes) {
		if (IEntitySkillHolder.class.isAssignableFrom(entityClass)) {
			if (!attributes.hasAttribute(LcAttributes.ENTITY_SKILL_COOLDOWN_SPEED)) {
				attributes.add(LcAttributes.ENTITY_SKILL_COOLDOWN_SPEED);
			}

			if (!attributes.hasAttribute(Attributes.ATTACK_SPEED)) {
				attributes.add(Attributes.ATTACK_SPEED);
			}
		}

		event.put(type, attributes.build());
	}

	static void addCommonAttributes(EntityAttributeModificationEvent event) {
		event.getTypes().forEach(type -> event.add(type, LcAttributes.DAMAGE_TAKEN_MULTIPLIER));
		for (var type : event.getTypes()) {
			for (var attribute : List.of(LcAttributes.RATIONALITY_RECOVERY_AMOUNT, LcAttributes.RATIONALITY_RECOVERY_INTERVAL,
					LcAttributes.RATIONALITY_RECOVERY_DELAY, LcAttributes.SOUL_RECOVERY_AMOUNT, LcAttributes.SOUL_RECOVERY_INTERVAL,
					LcAttributes.SOUL_RECOVERY_DELAY, LcAttributes.ATTACK_DAMAGE_MAIN_HAND, LcAttributes.ATTACK_DAMAGE_OFF_HAND,
					LcAttributes.ATTACK_SPEED_MAIN_HAND, LcAttributes.ATTACK_SPEED_OFF_HAND)) {
				if (!event.has(type, attribute)) {
					event.add(type, attribute);
				}
			}

			if (type == EntityType.PLAYER || type == LcEntityTypes.FACILITY_EMPLOYEE.get()) {
				for (var attribute : List.of(LcAttributes.FORTITUDE_POINTS, LcAttributes.PRUDENCE_POINTS,
						LcAttributes.TEMPERANCE_POINTS, LcAttributes.JUSTICE_POINTS, LcAttributes.WORK_SUCCESS_RATE, LcAttributes.WORK_SPEED)) {
					if (!event.has(type, attribute)) {
						event.add(type, attribute);
					}
				}
			}

			if (!event.has(type, LcAttributes.MAX_RATIONALITY)) {
				event.add(type, LcAttributes.MAX_RATIONALITY);
			}

			if (!event.has(type, LcAttributes.MAX_THE_SOUL)) {
				event.add(type, LcAttributes.MAX_THE_SOUL);
			}

			for (LcDamageType damageType : LcDamageType.values()) {
				if (!event.has(type, damageType.getDefense())) {
					event.add(type, damageType.getDefense());
				}

				if (!event.has(type, damageType.getVulnerable())) {
					event.add(type, damageType.getVulnerable());
				}
			}
		}
	}
}
