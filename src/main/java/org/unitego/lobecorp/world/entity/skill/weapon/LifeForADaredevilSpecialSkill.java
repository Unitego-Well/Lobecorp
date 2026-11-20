package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;

public class LifeForADaredevilSpecialSkill extends EntitySkill<Player> {
	public LifeForADaredevilSpecialSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean locksAttackHead() {
		return true;
	}

	@Override
	public double timeScale(Player player, EntitySkillRuntime<Player> runtime) {
		return WeaponTimeScaleUtil.attackSpeed(player, runtime);
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		return player.getMainHandItem().getItem() instanceof EgoWeaponItem weapon
				&& weapon.attackDefinition() instanceof SkillAttackDefinition component
				&& component.owns(this) && weapon.canUse(player);
	}

	@Override
	public void onWindupStart(Player player, EntitySkillRuntime<Player> runtime) {
		LifeForADaredevilSkill.begin(player, runtime, EgoWeaponAnimationDefinitions.LIFE_FOR_A_DAREDEVIL_SPECIAL,
				3, new int[]{10, 5}, 40, new int[]{14, 26}, new int[]{23, 37}, new int[]{10, 3});
	}

	@Override
	public void onActivate(Player player, EntitySkillRuntime<Player> runtime) {
		runtime.setTicksLeft(LifeForADaredevilSkill.activeDuration(runtime, 40));
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level().isClientSide()) {
			return;
		}
		if (!canUse(player, runtime)) {
			EntitySkillUtil.forceCancelSkill(player, this);
		}
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		LifeForADaredevilSkill.beginRecovery(runtime);
	}

	@Override
	public void onCancel(Player player, EntitySkillRuntime<Player> runtime) {
		LifeForADaredevilSkill.finish(player, runtime);
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
		LifeForADaredevilSkill.finish(player, runtime);
	}

}
