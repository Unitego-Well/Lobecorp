package org.unitego.lobecorp.util.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.EntityDangerLevels;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.entity.level.EntityDangerLevelState;

import java.util.Objects;
import java.util.Optional;

public class DangerLevelUtil {
	public static Optional<DangerLevel> get(ItemStack stack) {
		var level = stack.get(LcDataComponents.DANGER_LEVEL.get());
		if (level != null) {
			return Optional.of(level);
		}

		if (stack.getItem() instanceof SpawnEggItem) {
			var type = SpawnEggItem.getType(stack);
			if (type != null) {
				return get(type);
			}
		}

		return Optional.empty();
	}

	public static Optional<DangerLevel> get(Entity entity) {
		return entity.getExistingData(LcAttachmentTypes.DANGER_LEVEL)
				.filter(EntityDangerLevelState::initialized)
				.flatMap(EntityDangerLevelState::level);
	}

	public static Optional<DangerLevel> get(EntityType<?> type) {
		return EntityDangerLevels.get(type);
	}

	public static Item.Properties withLevel(Item.Properties properties, DangerLevel level) {
		return properties.component(LcDataComponents.DANGER_LEVEL.get(), Objects.requireNonNull(level));
	}

	public static Item.Properties set(Item.Properties properties, DangerLevel level) {
		return withLevel(properties, level);
	}

	public static Item.Properties clear(Item.Properties properties) {
		return properties.component(LcDataComponents.DANGER_LEVEL.get(), null);
	}

	public static void set(ItemStack stack, DangerLevel level) {
		stack.set(LcDataComponents.DANGER_LEVEL.get(), Objects.requireNonNull(level));
	}

	/// 移除物品的显式等级；刷怪蛋仍可查询其实体类型声明。
	public static void clear(ItemStack stack) {
		stack.remove(LcDataComponents.DANGER_LEVEL.get());
	}

	public static void set(Entity entity, DangerLevel level) {
		if (entity.level().isClientSide()) {
			return;
		}
		entity.setData(LcAttachmentTypes.DANGER_LEVEL,
				new EntityDangerLevelState(true, Optional.of(level)));
	}

	/// 保留已初始化的空附件，避免再次入场时恢复类型默认等级。
	public static void clear(Entity entity) {
		if (entity.level().isClientSide()) {
			return;
		}
		entity.setData(LcAttachmentTypes.DANGER_LEVEL, EntityDangerLevelState.CLEARED);
	}
}
