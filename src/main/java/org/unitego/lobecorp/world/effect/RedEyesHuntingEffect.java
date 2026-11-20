package org.unitego.lobecorp.world.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.world.item.component.equipment.HuntingComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;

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
		return owner.getMainHandItem().getItem() instanceof EgoWeaponItem main && main.component(HuntingComponent.class).isPresent()
				|| ItemHands.canUse(owner, InteractionHand.OFF_HAND) && owner.getOffhandItem().getItem() instanceof EgoWeaponItem off
				&& off.component(HuntingComponent.class).isPresent();
	}
}
