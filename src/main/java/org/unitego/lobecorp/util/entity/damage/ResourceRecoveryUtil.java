package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;

public class ResourceRecoveryUtil {
	/// 入场事件区分磁盘加载；已有资源的跨维度实体不重新初始化。
	public static void initialize(LivingEntity entity, boolean loadedFromDisk) {
		if (loadedFromDisk || entity instanceof Player || entity.hasData(LcAttachmentTypes.LC_RESOURCES)) {
			return;
		}

		double maximum = entity.getMaxHealth() * 0.5;
		var rationality = entity.getAttribute(LcAttributes.MAX_RATIONALITY);
		if (rationality != null) {
			rationality.setBaseValue(maximum);
		}

		var soul = entity.getAttribute(LcAttributes.MAX_THE_SOUL);
		if (soul != null) {
			soul.setBaseValue(maximum);
		}

		LcDamageUtil.refreshResources(entity);
	}

	public static void changed(LivingResourceChangeEvent event) {
		if (event.getNewValue() >= event.getOldValue() || event.getEntity().level().isClientSide()) {
			return;
		}

		var entity = event.getEntity();
		boolean spirit = event.getDamageType() == LcDamageType.SPIRIT;
		double delay = entity.getAttributeValue(spirit ? LcAttributes.RATIONALITY_RECOVERY_DELAY : LcAttributes.SOUL_RECOVERY_DELAY);
		entity.getData(LcAttachmentTypes.RESOURCE_RECOVERY).schedule(spirit ? 0 : 1, entity.level().getGameTime() + ticks(delay));
	}

	public static void tick(LivingEntity entity) {
		if (!entity.isAlive() || entity.level().isClientSide()) {
			return;
		}

		for (int channel = 0; channel < 2; channel++) {
			recover(entity, channel);
		}
	}

	private static void recover(LivingEntity entity, int channel) {
		boolean spirit = channel == 0;
		if (!entity.getAttributes().hasAttribute(spirit ? LcAttributes.MAX_RATIONALITY : LcAttributes.MAX_THE_SOUL)) {
			return;
		}

		var clock = entity.getData(LcAttachmentTypes.RESOURCE_RECOVERY);
		long now = entity.level().getGameTime();
		double interval = entity.getAttributeValue(spirit ? LcAttributes.RATIONALITY_RECOVERY_INTERVAL : LcAttributes.SOUL_RECOVERY_INTERVAL);
		float current = spirit ? LcDamageUtil.getRationality(entity) : LcDamageUtil.getTheSoul(entity);
		float maximum = spirit ? LcDamageUtil.getMaxRationality(entity) : LcDamageUtil.getMaxTheSoul(entity);
		if (spirit && current < 0) {
			return;
		}

		if (clock.next(channel) == 0 || current >= maximum) {
			clock.schedule(channel, now + ticks(interval));
			return;
		}

		if (now < clock.next(channel)) {
			return;
		}

		float amount = (float) entity.getAttributeValue(spirit ? LcAttributes.RATIONALITY_RECOVERY_AMOUNT : LcAttributes.SOUL_RECOVERY_AMOUNT);
		if (amount > 0) {
			if (spirit) {
				LcDamageUtil.setRationality(entity, current + amount);
			} else {
				LcDamageUtil.setTheSoul(entity, current + amount);
			}
		}

		clock.schedule(channel, now + ticks(interval));
	}

	private static long ticks(double seconds) {
		return Math.max(1L, (long) Math.ceil(seconds * 20));
	}
}
