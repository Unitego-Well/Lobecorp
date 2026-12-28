package org.unitego.lobecorp.util.entity.virtue;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtue.VirtueRating;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.ObjDoubleConsumer;

/// 可用于任意持有四德属性的生物，属性同步与持久化由引擎负责。
public class VirtueUtil {
	private static final double WORK_SUCCESS_PERCENTAGE_POINTS_PER_TEMPERANCE = 0.5;

	public static void setPoints(LivingEntity entity, VirtueType type, double points) {
		if (entity.level().isClientSide() || !Double.isFinite(points)) {
			return;
		}

		var attribute = entity.getAttribute(type.attribute());
		if (attribute != null) {
			attribute.setBaseValue(points);
			refresh(entity);
		}
	}

	public static double points(LivingEntity entity, VirtueType type) {
		return entity.getAttribute(type.attribute()) == null ? 0 : entity.getAttributeValue(type.attribute());
	}

	public static double basePoints(LivingEntity entity, VirtueType type) {
		var attribute = entity.getAttribute(type.attribute());
		return attribute == null ? 0.0 : attribute.getBaseValue();
	}

	public static void addBasePoints(LivingEntity entity, VirtueType type, double delta) {
		setPoints(entity, type, basePoints(entity, type) + delta);
	}

	public static VirtueRating rating(LivingEntity entity, VirtueType type) {
		return VirtueRating.of(Virtues.points(entity, type));
	}

	public static boolean meets(LivingEntity entity, VirtueType type, VirtueRating required) {
		return rating(entity, type).wireId() >= required.wireId();
	}

	public static void refresh(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		for (var type : VirtueType.values()) {
			if (entity.getAttribute(type.attribute()) == null) {
				continue;
			}

			refresh(entity, type);
		}
	}

	/// 只读取原版已有的脏集合；先取快照，避免派生属性写入改变正在遍历的集合。
	public static void refreshChanged(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}

		var dirty = entity.getAttributes().getAttributesToUpdate();
		if (dirty.isEmpty()) {
			return;
		}

		for (var changed : dirty.toArray(AttributeInstance[]::new)) {
			for (var type : VirtueType.values()) {
				if (changed.getAttribute().equals(type.attribute())) {
					refresh(entity, type);
					break;
				}
			}
		}
	}

	private static void refresh(LivingEntity entity, VirtueType type) {
		var id = modifierId(type);
		forEachBonus(type, points(entity, type), (attribute, amount) -> apply(entity, attribute, id, amount));
	}

	/// 只读该四德的固定加成，未同步的属性按服务端同一条派生规则还原。
	public static void visitBonuses(LivingEntity entity, VirtueType type, Consumer<Bonus> consumer) {
		var id = modifierId(type);
		forEachBonus(type, points(entity, type), (attribute, amount) -> {
			var instance = entity.getAttribute(attribute);
			if (instance == null) return;
			if (entity.level().isClientSide() && !attribute.value().isClientSyncable()) {
				consumer.accept(new Bonus(attribute, amount, 0, 0, false));
				return;
			}

			var modifier = instance.getModifier(id);
			double current = instance.getValue();
			if (modifier == null) {
				consumer.accept(new Bonus(attribute, 0, current, current, true));
				return;
			}

			// 只修改副本，保留其他来源、原版运算顺序和属性上下限。
			var before = new AttributeInstance(attribute, ignored -> {});
			before.replaceFrom(instance);
			before.removeModifier(id);
			consumer.accept(new Bonus(attribute, modifier.amount(), before.getValue(), current, true));
		});
	}

	private static Identifier modifierId(VirtueType type) {
		return Lobecorp.id("virtue/" + type.name().toLowerCase(Locale.ROOT));
	}

	private static void forEachBonus(VirtueType type, double points, ObjDoubleConsumer<Holder<Attribute>> consumer) {
		switch (type) {
			case FORTITUDE -> consumer.accept(Attributes.MAX_HEALTH, points);
			case PRUDENCE -> consumer.accept(LcAttributes.MAX_RATIONALITY, points);
			case TEMPERANCE -> {
				consumer.accept(Attributes.BLOCK_BREAK_SPEED, points * 0.02);
				consumer.accept(Attributes.ATTACK_KNOCKBACK, points * 0.015);
				consumer.accept(LcAttributes.WORK_SUCCESS_RATE, points * WORK_SUCCESS_PERCENTAGE_POINTS_PER_TEMPERANCE);
				consumer.accept(LcAttributes.WORK_SPEED, points);
			}
			case JUSTICE -> {
				consumer.accept(Attributes.MOVEMENT_SPEED, points * 0.001);
				consumer.accept(Attributes.ATTACK_SPEED, points * 0.01);
				consumer.accept(NeoForgeMod.SWIM_SPEED, points * 0.01);
			}
		}
	}

	private static void apply(LivingEntity entity, Holder<Attribute> attribute, Identifier id, double amount) {
		var instance = entity.getAttribute(attribute);
		if (instance == null) {
			return;
		}

		var old = instance.getModifier(id);
		if (amount == 0) {
			if (old != null) {
				instance.removeModifier(id);
			}
		} else if (old == null || old.amount() != amount) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	/// 原始修饰值与移除此四德前后的属性值。不同步时只有原始修饰值可用。
	public record Bonus(Holder<Attribute> attribute, double amount, double before, double current, boolean synced) {}
}
