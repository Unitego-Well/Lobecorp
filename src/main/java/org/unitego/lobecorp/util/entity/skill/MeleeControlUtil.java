package org.unitego.lobecorp.util.entity.skill;

import net.minecraft.world.InteractionHand;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.MeleeAttackDefinition;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;

public class MeleeControlUtil {
	private static final AttributeModifier MOVEMENT = new AttributeModifier(Lobecorp.id("melee_movement"),
			-0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	public static Identifier speedModifierId() {
		return MOVEMENT.id();
	}

	public static boolean usesNativeMelee(Player player) {
		var stack = player.getMainHandItem();
		return !player.isSpectator() && IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon weapon
				&& weapon.attackDefinition() instanceof MeleeAttackDefinition && weapon.canUse(player, stack)
				&& (!(weapon instanceof IItemOperations operations)
				|| operations.operation(stack, ItemOperation.ATTACK, InteractionHand.MAIN_HAND) == null);
	}

	public static void startNativeSwing(Player player) {
		if (usesNativeMelee(player)) {
			EntitySkillUtil.activeRuntimeData(player).beginNativeMeleeSwing(player.getMainHandItem(),
					player.level().getGameTime() + Math.max(1, player.getCurrentSwingDuration()));
			tick(player);
		}
	}

	public static void tick(LivingEntity entity) {
		var data = entity.getExistingDataOrNull(LcAttachmentTypes.ACTIVE_ENTITY_SKILLS);
		var speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
		if (data == null || speed == null) {
			return;
		}

		boolean active = entity.isAlive() && (data.active.stream().anyMatch(runtime -> runtime.usesMeleeControls()
				&& runtime.skill().logic().slowsMeleeMovement(runtime))
				|| entity instanceof Player player && data.hasNativeMeleeSwing(player.getMainHandItem(), entity.level().getGameTime()));
		if (active && !speed.hasModifier(MOVEMENT.id())) {
			speed.addTransientModifier(MOVEMENT);
		} else if (!active && speed.hasModifier(MOVEMENT.id())) {
			speed.removeModifier(MOVEMENT.id());
		}
	}

	public static void clear(LivingEntity entity) {
		var data = entity.getExistingDataOrNull(LcAttachmentTypes.ACTIVE_ENTITY_SKILLS);
		if (data != null) {
			data.clearNativeMeleeSwing();
		}
		tick(entity);
	}
}
