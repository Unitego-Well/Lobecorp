package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public abstract class AimedWeaponSkill extends EntitySkill<Player> {

	protected AimedWeaponSkill(Properties properties) {
		super(properties);
	}

	public static boolean usesAimControls(ItemStack stack) {
		return IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon weapon
				&& weapon.equipment().aimSkill().get().logic() instanceof AimedWeaponSkill;
	}

	protected static void shoot(Player player, ServerLevel level, WeaponSkillSource source) {
		var weapon = source.weapon();
		if (weapon.attackDefinition() instanceof RangedAttackDefinition ranged) {
			EgoWeaponUtil.beginCombat(player, weapon);
			var stack = player.getItemInHand(source.hand());
			ranged.shoot(level, player, weapon, source.hand(), stack, HandAttackAttributeUtil.damage(player, source.hand()));
			CombatPresentationPayload.send(level, Kind.RANGED_FIRE, player.blockPosition().getCenter(), Item.getId(stack.getItem()));
		}
	}

	public boolean acceptsInput(Player player, InteractionHand hand) {
		return true;
	}

	public abstract Identifier fireControl();

	public abstract Identifier lowerControl();
}
