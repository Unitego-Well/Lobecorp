package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.training_rabbits.TrainingRabbits;
import org.unitego.lobecorp.world.entity.projectile.MagicStarProjectile;

import java.util.function.UnaryOperator;

public interface AbnormalitieEntityTypes {
	DeferredRegister.Entities REGISTER = DeferredRegister.createEntities(Lobecorp.NAMESPACE);

	DeferredHolder<EntityType<?>, EntityType<StandInAbnormalityEntity>> STAND_IN_ABNORMALITY = register(
			"stand_in_abnormality", "Abnormality", "异想体", StandInAbnormalityEntity::new, MobCategory.MISC,
			builder -> builder.sized(0.6F, 1.4F));

	//region ZAYIN

	//endregion

	//region TETH

	DeferredHolder<EntityType<?>, EntityType<TrainingRabbits>> TRAINING_RABBITS = register(
			"training_rabbits", "Training Rabbits", "训练兔兔", TrainingRabbits::new, MobCategory.CREATURE,
			builder -> builder
					.sized(0.625F, 1.375F)
					.eyeHeight(1.0F)
					.clientTrackingRange(8)
					.updateInterval(2));

	//endregion

	//region HE

	//endregion

	//region WAW

	DeferredHolder<EntityType<?>, EntityType<TheQueenOfHatred>> THE_QUEEN_OF_HATRED = register(
			"the_queen_of_hatred", "The Queen Of Hatred", "憎恶皇后",
			TheQueenOfHatred::new, MobCategory.CREATURE, b -> b
					.sized(0.6F, 1.8F)
					.eyeHeight(1.62F));
	DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> MAGIC_NORMAL_STAR = register(
			"magic_normal_star", "Magic Normal Star", "魔法普通星星",
			MagicStarProjectile::new, MobCategory.MISC, b -> b.sized(
					MagicStarProjectile.StarSize.TINY.width(), MagicStarProjectile.StarSize.TINY.width()));
	DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> MAGIC_HOMING_STAR = register(
			"magic_homing_star", "Magic Homing Star", "魔法追踪星星",
			MagicStarProjectile::new, MobCategory.MISC, b -> b.sized(
					MagicStarProjectile.StarSize.TINY.width(), MagicStarProjectile.StarSize.TINY.width()));
	DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> MAGIC_BURST_STAR = register(
			"magic_burst_star", "Magic Burst Star", "魔法爆裂星星",
			MagicStarProjectile::new, MobCategory.MISC, b -> b.sized(
					MagicStarProjectile.StarSize.TINY.width(), MagicStarProjectile.StarSize.TINY.width()));

	//endregion

	//region ALEPH

	//endregion

	private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(
			String name, String enUs, String zhCn, EntityType.EntityFactory<T> factory,
			MobCategory category, UnaryOperator<EntityType.Builder<T>> builder) {
		return LcEntityTypes.register(REGISTER, name, enUs, zhCn, factory, category, builder);
	}

	static void init(IEventBus iEventBus) {

		REGISTER.register(iEventBus);
	}
}
