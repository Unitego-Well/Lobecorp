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
		return rating(entity, type).ordinal() >= required.ordinal();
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
		double points = points(entity, type);
		var id = Lobecorp.id("virtue/" + type.name().toLowerCase(Locale.ROOT));
		switch (type) {
			case FORTITUDE -> apply(entity, Attributes.MAX_HEALTH, id, points);
			case PRUDENCE -> apply(entity, LcAttributes.MAX_RATIONALITY, id, points);
			case TEMPERANCE -> {
				apply(entity, Attributes.BLOCK_BREAK_SPEED, id, points * 0.02);
				apply(entity, Attributes.ATTACK_KNOCKBACK, id, points * 0.015);
				apply(entity, LcAttributes.WORK_SUCCESS_RATE, id, points * WORK_SUCCESS_PERCENTAGE_POINTS_PER_TEMPERANCE);
				apply(entity, LcAttributes.WORK_SPEED, id, points);
			}
			case JUSTICE -> {
				apply(entity, Attributes.MOVEMENT_SPEED, id, points * 0.001);
				apply(entity, Attributes.ATTACK_SPEED, id, points * 0.01);
				apply(entity, NeoForgeMod.SWIM_SPEED, id, points * 0.01);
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
}
