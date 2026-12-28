package org.unitego.lobecorp.registry.world.entity;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.abnormalities.CatalogProxyType;
import org.unitego.abnormalities.CatalogTypes;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.registry.world.item.LcCreativeModeTabs;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.containment.AbnormalityCatalog;
import org.unitego.lobecorp.world.entity.abnormalitie.StandInAbnormalityEntity;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.training_rabbits.TrainingRabbits;
import org.unitego.lobecorp.world.entity.projectile.MagicStarProjectile;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

public interface AbnormalitieEntityTypes {
	DeferredRegister.Entities REGISTER = CatalogTypes.ENTITIES;

	DeferredHolder<EntityType<?>, EntityType<StandInAbnormalityEntity>> STAND_IN_ABNORMALITY =
			CatalogProxyType.register(StandInAbnormalityEntity::new);

	DeferredHolder<EntityType<?>, EntityType<TrainingRabbits>> TRAINING_RABBITS = specimen(
			"training_rabbits", "Training Rabbits", "训练兔兔", TrainingRabbits::new);
	DeferredHolder<EntityType<?>, EntityType<TheQueenOfHatred>> THE_QUEEN_OF_HATRED = specimen(
			"the_queen_of_hatred", "The Queen Of Hatred", "憎恶皇后", TheQueenOfHatred::new);
	DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> MAGIC_NORMAL_STAR =
			star("magic_normal_star", "Magic Normal Star", "魔法普通星星");
	DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> MAGIC_HOMING_STAR =
			star("magic_homing_star", "Magic Homing Star", "魔法追踪星星");
	DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> MAGIC_BURST_STAR =
			star("magic_burst_star", "Magic Burst Star", "魔法爆裂星星");

	Map<String, DeferredHolder<EntityType<?>, EntityType<StandInAbnormalityEntity>>> CATALOG_STAND_INS =
			registerCatalogStandIns();

	private static Map<String, DeferredHolder<EntityType<?>, EntityType<StandInAbnormalityEntity>>> registerCatalogStandIns() {
		var existing = new HashSet<Identifier>();
		for (var registered : REGISTER.getEntries()) {
			existing.add(registered.getId());
		}
		var standIns = new LinkedHashMap<String, DeferredHolder<EntityType<?>, EntityType<StandInAbnormalityEntity>>>();
		for (var entry : AbnormalityCatalog.builtIn().entries()) {
			if (existing.contains(Identifier.fromNamespaceAndPath(REGISTER.getNamespace(), entry.id()))) {
				continue;
			}
			standIns.put(entry.id(), specimen(entry.id(), entry.english(), entry.chinese(), StandInAbnormalityEntity::new));
		}
		return Collections.unmodifiableMap(standIns);
	}

	private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> specimen(
			String name, String english, String chinese, EntityType.EntityFactory<T> factory) {
		var holder = CatalogTypes.specimen(name, factory);
		translate(holder, english, chinese);
		return holder;
	}

	private static DeferredHolder<EntityType<?>, EntityType<MagicStarProjectile>> star(
			String name, String english, String chinese) {
		var holder = CatalogTypes.star(name, MagicStarProjectile::new);
		translate(holder, english, chinese);
		return holder;
	}

	private static <T extends Entity> void translate(DeferredHolder<EntityType<?>, EntityType<T>> holder,
	                                                 String english, String chinese) {
		LangHandler.creates(Lobecorp.NAMESPACE, english, chinese, (lang, text) -> lang.entityTypeText(holder, text));
	}

	static void init() {
		CatalogTypes.creativeTab(() -> LcCreativeModeTabs.SPAWN_EGGS.getKey());
	}
}
