package org.unitego.lobecorp.util.entity.skill;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.entity.skill.EntitySkillCastRequest;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.equipment.WeaponAttackSkill;
import org.unitego.lobecorp.world.entity.skill.equipment.WeaponSkillSource;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public interface WeaponSkillUtil {
	static boolean control(Player player, IEgoWeapon weapon, InteractionHand hand, IEntitySkill<Player> skill, Identifier action) {
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			var source = runtime.weaponSource();
			if (runtime.skill().logic() == skill.logic() && source != null && source.weapon() == weapon && source.hand() == hand
					&& source.valid(player)) {
				return runtime.control(action);
			}
		}
		return false;
	}

	@SuppressWarnings("unchecked")
	static boolean cast(Player player, IEgoWeapon weapon, InteractionHand hand, IEntitySkill<Player> skill) {
		var source = new WeaponSkillSource(weapon, hand, player.getItemInHand(hand));
		if (!source.valid(player)) {
			return false;
		}
		var entry = player.getItemInHand(hand).getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY)
				.entries().filter(candidate -> candidate.logic().equals(skill.id())).findFirst();
		if (entry.isEmpty()) {
			return false;
		}
		var operations = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		operations.requestedEntry = entry.get();
		if (operations.pinnedEntry != null && !operations.pinnedEntry.equals(entry.get())) {
			operations.requestedEntry = null;
			return false;
		}
		var configured = entry.get().resolve(BuiltInRegistries.ITEM.getKey(weapon.asItem()));
		if (configured.isEmpty()) {
			return false;
		}
		var request = new EntitySkillCastRequest<>((IEntitySkill<Player>) configured.get(), null, null, source,
				player.getData(LcAttachmentTypes.ITEM_OPERATIONS).processingInput);
		if (!EntitySkillUtil.canRequest(player, request) || !EntitySkillUtil.cast(player, request).started()) {
			return false;
		}
		approach(player, weapon, configured.get());
		return true;
	}

	static void cancelSource(Player player, InteractionHand hand) {
		if (!player.hasData(LcAttachmentTypes.ACTIVE_ENTITY_SKILLS)) {
			return;
		}
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			var source = runtime.weaponSource();
			if (source != null && source.hand() == hand) {
				EntitySkillUtil.cancelRuntime(player, runtime, true);
			}
		}
		var sequences = EntitySkillUtil.activeRuntimeData(player).multiStageSequences;
		sequences.entrySet().removeIf(entry -> {
			var runtime = entry.getValue().pendingRuntime();
			return runtime != null && runtime.weaponSource() != null && runtime.weaponSource().hand() == hand;
		});
		EntitySkillUtil.activeRuntimeData(player).predictions.values().removeIf(runtime ->
				runtime.weaponSource() != null && runtime.weaponSource().hand() == hand);
	}

	@SuppressWarnings("unchecked")
	static boolean castEntry(Player player, IEgoWeapon weapon, InteractionHand hand, Identifier id) {
		var stack = player.getItemInHand(hand);
		var entry = stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY).find(id);
		if (entry.isEmpty()) {
			return false;
		}
		var operations = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		operations.requestedEntry = entry.get();
		if (operations.pinnedEntry != null && !operations.pinnedEntry.equals(entry.get())) {
			operations.requestedEntry = null;
			return false;
		}
		var resolved = entry.get().resolve(BuiltInRegistries.ITEM.getKey(weapon.asItem()));
		if (resolved.isEmpty()) {
			return false;
		}
		var request = new EntitySkillCastRequest<>((IEntitySkill<Player>) resolved.get(), null, null,
				new WeaponSkillSource(weapon, hand, stack),
				player.getData(LcAttachmentTypes.ITEM_OPERATIONS).processingInput);
		if (!EntitySkillUtil.canRequest(player, request) || !EntitySkillUtil.cast(player, request).started()) {
			return false;
		}
		approach(player, weapon, resolved.get());
		return true;
	}

	private static void approach(Player player, IEgoWeapon weapon, IEntitySkill<?> skill) {
		var operations = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		if (!player.level().isClientSide() && operations.processingInput > 0 && operations.forward
				&& !weapon.attackDefinition().remote() && !skill.logic().standardAttackControls()
				&& (skill.isBasicAttack() || skill.logic() instanceof WeaponAttackSkill)) {
			MeleeApproachUtil.approach(player, weapon);
		}
	}
}
