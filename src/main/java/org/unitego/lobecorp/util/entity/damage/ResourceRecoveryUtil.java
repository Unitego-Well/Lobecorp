package org.unitego.lobecorp.util.entity.damage;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.EntityUtil;
import org.unitego.lobecorp.world.entity.damage.ResourceRecoveryState;

public class ResourceRecoveryUtil {
	private static final int RATIONALITY = 0;
	private static final int SOUL = 1;
	private static final int SOUL_DEPLETION_WAIT_SECONDS = 60;
	private static final int BOSS_SOUL_DEPLETION_WAIT_SECONDS = 30;
	private static final float RECOVERY_RATIO = 0.01F;
	private static final float BOSS_RECOVERY_RATIO = 0.05F;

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
		if (event.getSource() != null) {
			onDamage(entity);
			return;
		}

		var clock = entity.getData(LcAttachmentTypes.RESOURCE_RECOVERY);
		pause(entity, clock, event.getDamageType() == LcDamageType.SPIRIT ? RATIONALITY : SOUL);
	}

	public static void onDamage(LivingEntity entity) {
		if (entity.level().isClientSide() || EntityUtil.isBoss(entity)) {
			return;
		}

		var clock = entity.getData(LcAttachmentTypes.RESOURCE_RECOVERY);
		pause(entity, clock, RATIONALITY);
		pause(entity, clock, SOUL);
	}

	public static void soulDepletionChanged(LivingEntity entity, boolean depleted) {
		var clock = entity.getData(LcAttachmentTypes.RESOURCE_RECOVERY);
		int wait = EntityUtil.isBoss(entity) ? BOSS_SOUL_DEPLETION_WAIT_SECONDS : SOUL_DEPLETION_WAIT_SECONDS;
		clock.setSoulDepletedUntil(depleted ? entity.level().getGameTime() + ticks(wait) : 0);
	}

	public static void tick(LivingEntity entity) {
		if (!entity.isAlive() || entity.level().isClientSide()) {
			return;
		}

		recover(entity, RATIONALITY);
		recover(entity, SOUL);
	}

	private static void pause(LivingEntity entity, ResourceRecoveryState clock, int channel) {
		var attribute = channel == RATIONALITY ? LcAttributes.RATIONALITY_RECOVERY_DELAY : LcAttributes.SOUL_RECOVERY_DELAY;
		clock.delayUntil(channel, entity.level().getGameTime() + ticks(entity.getAttributeValue(attribute)));
	}

	private static void recover(LivingEntity entity, int channel) {
		boolean spirit = channel == RATIONALITY;
		if (!entity.getAttributes().hasAttribute(spirit ? LcAttributes.MAX_RATIONALITY : LcAttributes.MAX_THE_SOUL)) {
			return;
		}

		var clock = entity.getData(LcAttachmentTypes.RESOURCE_RECOVERY);
		long now = entity.level().getGameTime();
		double interval = entity.getAttributeValue(spirit ? LcAttributes.RATIONALITY_RECOVERY_INTERVAL : LcAttributes.SOUL_RECOVERY_INTERVAL);
		float current = spirit ? LcDamageUtil.getRationality(entity) : LcDamageUtil.getTheSoul(entity);
		float maximum = spirit ? LcDamageUtil.getMaxRationality(entity) : LcDamageUtil.getMaxTheSoul(entity);
		if (current >= maximum || spirit && current < 0) {
			return;
		}

		if (clock.next(channel) == 0) {
			clock.schedule(channel, now + ticks(interval));
			return;
		}

		if (now < clock.next(channel) || !spirit && now < clock.soulDepletedUntil()) {
			return;
		}

		double base = entity.getAttributeValue(spirit ? LcAttributes.RATIONALITY_RECOVERY_AMOUNT : LcAttributes.SOUL_RECOVERY_AMOUNT);
		float ratio = EntityUtil.isBoss(entity) ? BOSS_RECOVERY_RATIO : RECOVERY_RATIO;
		float amount = (float) (base + maximum * ratio);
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
