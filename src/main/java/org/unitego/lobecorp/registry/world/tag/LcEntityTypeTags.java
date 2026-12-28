package org.unitego.lobecorp.registry.world.tag;

import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public interface LcEntityTypeTags {
	TagKey<EntityType<?>> ORDEAL_INDIGO = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("containment:ordeal/indigo"));
	TagKey<EntityType<?>> ORDEAL_AMBER = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("containment:ordeal/amber"));
	TagKey<EntityType<?>> ORDEAL_CRIMSON = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("containment:ordeal/crimson"));
	TagKey<EntityType<?>> ORDEAL_GREEN = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("containment:ordeal/green"));
	TagKey<EntityType<?>> ORDEAL_VIOLET = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("containment:ordeal/violet"));
	TagKey<EntityType<?>> ORDEAL_WHITE = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("containment:ordeal/white"));
	TagKey<EntityType<?>> ABNORMALITIE = create("abnormalitie", "Abnormalitie", "异想体");
	TagKey<EntityType<?>> BOSS = create("boss", "Boss", "首领");

	static void init() {
	}

	private static TagKey<EntityType<?>> create(String name, String enUs, String zhCn) {
		return LcTags.create(Registries.ENTITY_TYPE, name, enUs, zhCn);
	}
}
