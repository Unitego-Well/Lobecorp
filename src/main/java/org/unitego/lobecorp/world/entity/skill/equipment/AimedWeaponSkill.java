package org.unitego.lobecorp.world.entity.skill.equipment;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.item.equipment.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public abstract class AimedWeaponSkill extends EntitySkill<Player> {

	protected AimedWeaponSkill(Properties properties) {
		super(properties);
	}

	public static boolean usesAimControls(ItemStack stack) {
		return stack.getItem() instanceof IEgoWeapon weapon
				&& weapon.equipment().aimSkill().get().logic() instanceof AimedWeaponSkill;
	}

	protected static void shoot(Player player, ServerLevel level, WeaponSkillSource source) {
		var weapon = source.weapon();
		if (weapon.attackDefinition() instanceof RangedAttackDefinition ranged) {
			EgoEquipmentUtil.beginCombat(player, weapon);
			var stack = player.getItemInHand(source.hand());
			var plan = weapon.plan(player, HandAttackAttributeUtil.damage(player, source.hand()), stack);
			ranged.shot().shoot(level, player, weapon, source.hand(), plan);
			level.playSound(null, player.blockPosition(), ranged.sound().get(), SoundSource.PLAYERS, .6F, 1);
		}
	}

	public boolean acceptsInput(Player player, InteractionHand hand) {
		return true;
	}

	public abstract Identifier fireControl();

	public abstract Identifier lowerControl();
}
