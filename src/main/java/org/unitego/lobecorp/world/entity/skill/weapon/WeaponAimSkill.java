package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponUseState;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;

import java.util.Optional;

public class WeaponAimSkill extends EntitySkill<Player> {
	public WeaponAimSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		return source != null && source.valid(player)
				&& source.weapon().attackDefinition() instanceof RangedAttackDefinition ranged && ranged.aiming();
	}

	@Override
	public void onWindupStart(Player player, EntitySkillRuntime<Player> runtime) {
		if (!player.level().isClientSide()) {
			refresh(player, runtime);
		}
	}

	public static void refresh(Player player, EntitySkillRuntime<?> runtime) {
		var source = runtime.weaponSource();
		if (source != null) {
			var state = player.getData(LcAttachmentTypes.WEAPON_USE);
			var charge = new WeaponUseState.Charge(BuiltInRegistries.ITEM.getKey(source.weapon().asItem()),
					player.level().getGameTime(), source.weapon().cadence().interval(player, source.hand()),
					WeaponUseState.Mode.AIMING);
			player.setData(LcAttachmentTypes.WEAPON_USE, state.with(source.hand(), Optional.of(charge)));
		}
	}

	@Override
	public void onActivate(Player player, EntitySkillRuntime<Player> runtime) {
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		if (!player.level().isClientSide() && (source == null || !source.valid(player)
				|| !player.isUsingItem() || player.getUsedItemHand() != source.hand())) {
			EntitySkillUtil.forceCancelSkill(player, this);
		}
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		onCancel(player, runtime);
	}

	@Override
	public void onCancel(Player player, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		if (!player.level().isClientSide() && source != null) {
			player.setData(LcAttachmentTypes.WEAPON_USE,
					player.getData(LcAttachmentTypes.WEAPON_USE).with(source.hand(), Optional.empty()));
		}
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
	}
}
