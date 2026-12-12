package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.MimicrySkill;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationBinding;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

public class MimicryOperations implements IWeaponOperations {
	@Override
	public ItemOperationBinding binding(ItemOperation operation) {
		return operation == ItemOperation.ATTACK ? ItemOperationBinding.COMBO : ItemOperationBinding.CLICK;
	}

	@Override
	public boolean perform(EgoWeaponItem weapon, Player player, InteractionHand hand, ItemOperation operation,
	                       ItemOperationPhase phase) {
		if (player.level().isClientSide()) {
			return true;
		}
		if (operation == ItemOperation.USE && phase == ItemOperationPhase.PRESS) {
			return WeaponSkillUtil.castDefenseEntry(player, weapon, hand, ItemSkills.SECONDARY);
		}

		var runtime = WeaponSkillUtil.activeEntry(player, weapon, hand, ItemSkills.SECONDARY);
		if (runtime == null) {
			runtime = WeaponSkillUtil.activeEntry(player, weapon, hand, ItemSkills.PRIMARY);
		}

		if (runtime == null || runtime.isOrdinaryWeaponRecovery()) {
			boolean bufferedRelease = phase == ItemOperationPhase.RELEASE
					&& player.getData(LcAttachmentTypes.ITEM_OPERATIONS).pinnedEntry != null;
			if (operation != ItemOperation.ATTACK || phase != ItemOperationPhase.PRESS && !bufferedRelease) {
				return true;
			}
			return WeaponSkillUtil.castEntry(player, weapon, hand, ItemSkills.PRIMARY)
					&& (!bufferedRelease || WeaponSkillUtil.controlEntry(player, weapon, hand, ItemSkills.PRIMARY, MimicrySkill.ATTACK_RELEASE));
		}
		var action = switch (phase) {
			case PRESS -> MimicrySkill.ATTACK_PRESS;
			case RELEASE -> operation == ItemOperation.ATTACK ? MimicrySkill.ATTACK_RELEASE : MimicrySkill.GUARD_RELEASE;
			case CANCEL -> operation == ItemOperation.ATTACK ? MimicrySkill.ATTACK_CANCEL : MimicrySkill.GUARD_RELEASE;
			default -> null;
		};
		if (action == null || runtime.control(action)) {
			return true;
		}
		var input = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		input.requestedEntry = runtime.skill() instanceof ConfiguredSkill<?> configured ? configured.entry() : null;
		input.requestedRuntimeId = runtime.id();
		return false;
	}
}
