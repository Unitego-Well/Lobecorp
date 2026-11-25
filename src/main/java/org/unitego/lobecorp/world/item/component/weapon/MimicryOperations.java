package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.skill.MimicryWeaponSkills;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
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
			return WeaponSkillUtil.cast(player, weapon, hand, MimicryWeaponSkills.GUARD.get());
		}
		var runtime = EntitySkillUtil.getActiveSkills(player).stream()
				.filter(active -> active.skill().logic() instanceof MimicrySkill && active.weaponSource() != null
						&& active.weaponSource().weapon() == weapon && active.weaponSource().hand() == hand)
				.findFirst().orElse(null);
		if (runtime == null || runtime.isOrdinaryWeaponRecovery()) {
			boolean bufferedRelease = phase == ItemOperationPhase.RELEASE
					&& player.getData(LcAttachmentTypes.ITEM_OPERATIONS).pinnedEntry != null;
			if (operation != ItemOperation.ATTACK || phase != ItemOperationPhase.PRESS && !bufferedRelease) {
				return true;
			}
			var attack = MimicryWeaponSkills.ATTACK.get();
			return WeaponSkillUtil.cast(player, weapon, hand, attack)
					&& (!bufferedRelease || WeaponSkillUtil.control(player, weapon, hand, attack, MimicrySkill.ATTACK_RELEASE));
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
		var entries = player.getItemInHand(hand).getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
		input.requestedEntry = entries.entries().filter(entry -> entry.logic().equals(runtime.skill().id())).findFirst().orElse(null);
		return false;
	}
}
