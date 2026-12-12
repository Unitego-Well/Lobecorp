package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.ordeal.violet.GrantUsLove;

import java.util.function.UnaryOperator;

public interface OrdealEntityTypes {
	DeferredRegister.Entities REGISTER = DeferredRegister.createEntities(Lobecorp.NAMESPACE);
	DeferredHolder<EntityType<?>, EntityType<FruitOfUnderstanding>> FRUIT_OF_UNDERSTANDING = register(
			"fruit_of_understanding", "Fruit of Understanding", "理解的果实", FruitOfUnderstanding::new, MobCategory.MONSTER,
			builder -> builder
					.sized(1.7F, 1.7F)
					.eyeHeight(1.0F)
					.clientTrackingRange(8)
					.updateInterval(3));
	DeferredHolder<EntityType<?>, EntityType<GrantUsLove>> GRANT_US_LOVE = register(
			"grant_us_love", "Grant Us Love", "请给我们爱！！！", GrantUsLove::new, MobCategory.MONSTER,
			builder -> builder
					.fireImmune()
					.immuneTo(Blocks.POWDER_SNOW)
					.sized(2.0F, 5.0F)
					.eyeHeight(2.5F)
					.clientTrackingRange(8)
					.updateInterval(2));

	//region 靛蓝色
	DeferredHolder<EntityType<?>, EntityType<Sweeper>> SWEEPER = register(
			"sweeper", "Sweeper", "清道夫", Sweeper::new, MobCategory.MONSTER, sweeperBuilder -> sweeperBuilder
					.sized(0.6F, 1.8F)
					.eyeHeight(1.62F));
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
