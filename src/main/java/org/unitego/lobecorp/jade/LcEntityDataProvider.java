package org.unitego.lobecorp.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.world.entity.damage.LcDamageContext;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IServerDataProvider;

public enum LcEntityDataProvider implements IServerDataProvider<EntityAccessor> {
	INSTANCE;

	public static final Identifier UID = Lobecorp.id("entity_information");
	public static final String DATA_KEY = "lobecorp_entity_information";

	@Override
	public void appendServerData(CompoundTag serverData, EntityAccessor accessor) {
		var entity = accessor.getEntity();
		var data = new CompoundTag();
		var dangerLevel = entity instanceof ItemEntity item
				? DangerLevelUtil.get(item.getItem()) : DangerLevelUtil.get(entity);
		dangerLevel.ifPresent(level -> data.putInt("danger_level", level.getId()));
		if (entity instanceof LivingEntity living) {
			LcDamageContext.effectiveResistance(living).forEach((type, value) -> data.putDouble(type.name(), value));

			if (living.getAttributes().hasAttribute(LcAttributes.MAX_RATIONALITY)) {
				data.putFloat("rationality", LcDamageUtil.getRationality(living));
				data.putFloat("max_rationality", LcDamageUtil.getMaxRationality(living));
			}

			if (living.getAttributes().hasAttribute(LcAttributes.MAX_THE_SOUL)) {
				data.putFloat("soul", LcDamageUtil.getTheSoul(living));
				data.putFloat("max_soul", LcDamageUtil.getMaxTheSoul(living));
			}
		}

		serverData.put(DATA_KEY, data);
	}

	@Override
	public Identifier getUid() {
		return UID;
	}
}
