package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.util.world.GroundUtil;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.ParadiseSpikeEffect;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponComponent;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponShot;

import java.util.List;

/// 失乐园普通尖刺攻击入口；不授予缺少白夜资格系统的强攻能力。
public class ParadiseLostItem extends EgoWeaponItem {
	public static final IWeaponShot SHOT = (IWeaponShot.WithSource) (level, owner, weapon, _, stack, plan) ->
			((ParadiseLostItem) weapon).normalAttack(level, owner, weapon, stack, plan.channels());

	public ParadiseLostItem(Properties properties, List<IWeaponComponent> components) {
		super(properties, components);
	}

	/// 沿视线每 0.2 格寻找附近两格的目标，在目标脚下生成固定地面尖刺。
	public void normalAttack(ServerLevel level, LivingEntity owner, IEgoWeapon weapon) {
		var stack = weapon.heldStack(owner);
		normalAttack(level, owner, weapon, stack, EgoWeaponUtil.channels(owner, stack));
	}

	private void normalAttack(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, ItemStack stack, List<LcDamageType> channels) {
		if (!owner.isAlive() || owner.level() != level) {
			return;
		}
		Vec3 origin = owner.getEyePosition();
		Vec3 end = origin.add(owner.getLookAngle().scale(30));
		// 尖刺在目标脚下生成，沿用来源寻敌规则，不把它误当成会被沿途墙体截断的飞行弹丸。
		double distance = origin.distanceTo(end);
		Vec3 anchor = end;
		for (int step = 0; step <= 150 && step * .2 <= distance; step++) {
			Vec3 sample = origin.add(owner.getLookAngle().scale(step * .2));
			var targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(sample, sample).inflate(2),
					target -> EgoWeaponUtil.accepts(owner, target, weapon));
			if (!targets.isEmpty()) {
				anchor = targets.get(owner.getRandom().nextInt(targets.size())).position();
				break;
			}
		}
		Vec3 ground = GroundUtil.findLoadedGround(level, anchor, owner);
		if (ground != null) {
			// 原普通攻击只创建一个尖刺，targetNumber 固定为 1。
			SkillVirtualEntities.add(new ParadiseSpikeEffect(level, owner, weapon, ground, 1, stack, channels));
		}
	}

	/// 来源的范围尖刺算法；只提供明确入口，白夜资格、护盾及启动动作未定义，不自动绑定使用操作。
	public void areaAttack(ServerLevel level, LivingEntity owner, IEgoWeapon weapon) {
		if (!owner.isAlive() || owner.level() != level) {
			return;
		}
		var origin = owner.position();
		var targets = level.getEntitiesOfClass(LivingEntity.class,
				new AABB(origin.x - 8, origin.y - 3, origin.z - 8, origin.x + 8, origin.y + 3, origin.z + 8),
				target -> EgoWeaponUtil.accepts(owner, target, weapon));
		var stack = weapon.heldStack(owner);
		var channels = EgoWeaponUtil.channels(owner, stack);
		for (var target : targets) {
			var ground = GroundUtil.findLoadedGround(level, target.position(), owner);
			if (ground != null) {
				SkillVirtualEntities.add(new ParadiseSpikeEffect(level, owner, weapon, ground, targets.size(), stack, channels));
			}
		}
	}

}
