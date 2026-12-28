package org.unitego.lobecorp.registry.world.entity;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.EntityCorpse;

import java.util.function.UnaryOperator;

public interface LcEntityTypes {
	DeferredRegister.Entities REGISTER = DeferredRegister.createEntities(Lobecorp.NAMESPACE);

	DeferredHolder<EntityType<?>, EntityType<EntityCorpse<?>>> ENTITY_CORPSE = LcEntityTypes.register(REGISTER,
			"entity_corpse", "Entity Corpse", "实体尸体", EntityCorpse::new, MobCategory.MISC);


	static void init(IEventBus iEventBus) {
		TranslationRegistry.register("entity.ego_equipment.love_and_hate_star", "Love and Hate", "爱与恨");
		REGISTER.register(iEventBus);
		AbnormalitieEntityTypes.init();
		OrdealEntityTypes.init(iEventBus);
		iEventBus.addListener((EntityAttributeCreationEvent _) -> EntityDangerLevels.declare());
	}

	static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(
			DeferredRegister.Entities register,
			String name, String enUs, String zhCn,
			EntityType.EntityFactory<T> factory,
			MobCategory category, UnaryOperator<EntityType.Builder<T>> builder
	) {
		DeferredHolder<EntityType<?>, EntityType<T>> holder = register.registerEntityType(name, factory, category, builder);
		LangHandler.creates(register.getNamespace(), enUs, zhCn,
				(langSet, txt) -> langSet.entityTypeText(holder, txt));
		return holder;
	}

	static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(
			DeferredRegister.Entities register,
			String name, String enUs, String zhCn,
			EntityType.EntityFactory<T> factory, MobCategory category
	) {
		return register(register, name, enUs, zhCn, factory, category, UnaryOperator.identity());
	}
}
