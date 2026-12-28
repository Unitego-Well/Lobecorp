package org.unitego.lobecorp.util.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.seedoflight.api.combat.CombatAttachments;
import org.unitego.seedoflight.api.combat.CombatAttachments.DangerState;
import org.unitego.seedoflight.api.combat.DangerRating;
import org.unitego.seedoflight.api.combat.DangerRating.Grade;

import java.util.Optional;

public class DangerLevelUtil {
	public static Optional<DangerLevel> get(ItemStack stack) {
		return DangerRating.get(stack).map(grade -> DangerLevel.valueOf(grade.name()));
	}

	public static Optional<DangerLevel> get(Entity entity) {
		return DangerRating.get(entity).map(grade -> DangerLevel.valueOf(grade.name()));
	}

	public static Optional<DangerLevel> get(EntityType<?> type) {
		return DangerRating.get(type).map(grade -> DangerLevel.valueOf(grade.name()));
	}

	public static Item.Properties withLevel(Item.Properties properties, DangerLevel level) {
		return properties.component(LcDataComponents.DANGER_LEVEL.get(), level.getSerializedName());
	}

	public static Item.Properties set(Item.Properties properties, DangerLevel level) {
		return withLevel(properties, level);
	}

	public static Item.Properties clear(Item.Properties properties) {
		return properties.component(LcDataComponents.DANGER_LEVEL.get(), null);
	}

	public static void set(ItemStack stack, DangerLevel level) {
		stack.set(LcDataComponents.DANGER_LEVEL.get(), level.getSerializedName());
	}

	/// 移除物品的显式等级；刷怪蛋仍可查询其实体类型声明。
	public static void clear(ItemStack stack) {
		stack.remove(LcDataComponents.DANGER_LEVEL.get());
	}

	public static void set(Entity entity, DangerLevel level) {
		if (entity.level().isClientSide()) return;

		entity.setData(CombatAttachments.DANGER_LEVEL,
				new DangerState(true, Optional.of(Grade.valueOf(level.name()))));
	}

	/// 保留已初始化的空附件，避免再次入场时恢复类型默认等级。
	public static void clear(Entity entity) {
		if (entity.level().isClientSide()) return;

		entity.setData(CombatAttachments.DANGER_LEVEL, new DangerState(true, Optional.empty()));
	}
}
