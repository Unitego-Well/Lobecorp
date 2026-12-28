package org.unitego.lobecorp.world.effect;

import org.unitego.egoequipment.WeaponCatalog;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.item.ItemHands;

/// 狩猎启动条件原项目尚未定义；效果可由技能或命令明确授予，离手立即失效。
public class RedEyesHuntingEffect extends BasicMobEffect {
	public RedEyesHuntingEffect(MobEffectCategory category, int colour) {
		super(category, colour);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity owner, int amplifier) {
		return WeaponCatalog.hunting(owner.getMainHandItem())
				|| ItemHands.canUse(owner, InteractionHand.OFF_HAND) && WeaponCatalog.hunting(owner.getOffhandItem());
	}
}
