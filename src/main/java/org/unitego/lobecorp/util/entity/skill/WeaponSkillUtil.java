package org.unitego.lobecorp.util.entity.skill;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.entity.skill.*;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponAttackSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponSkillSource;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationState;

public interface WeaponSkillUtil {
	static boolean control(Player player, IEgoWeapon weapon, InteractionHand hand, IEntitySkill<Player> skill, Identifier action) {
		var entry = installedBinding(player, weapon, hand, skill);
		return entry != null && controlEntry(player, weapon, hand, entry.id(), action);
	}

	static boolean controlEntry(Player player, IEgoWeapon weapon, InteractionHand hand, Identifier entryId, Identifier action) {
		var runtime = activeEntry(player, weapon, hand, entryId);
		return runtime != null && runtime.control(action);
	}

	static @Nullable EntitySkillRuntime<?> activeEntry(Player player, IEgoWeapon weapon, InteractionHand hand, Identifier entryId) {
		var installed = player.getItemInHand(hand).getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY).find(entryId).orElse(null);
		if (installed == null) {
			return null;
		}

		EntitySkillRuntime<?> match = null;
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			var source = runtime.weaponSource();
			if (source != null && source.weapon() == weapon && source.hand() == hand && source.valid(player)
					&& runtime.skill() instanceof ConfiguredSkill<?> configured && configured.entry() != null) {
				var entry = configured.entry();
				if (entry.id().equals(entryId) && entry.installation().equals(installed.installation()) && entry.logic().equals(installed.logic())) {
					if (match != null) {
						return null;
					}

					match = runtime;
				}
			}
		}

		return match;
	}

	static @Nullable ItemSkillEntry boundEntry(IEgoWeapon weapon, IEntitySkill<?> skill) {
		if (skill instanceof ConfiguredSkill<?> configured && configured.entry() != null) {
			return configured.entry();
		}

		var defaults = weapon.asItem().components().getOrDefault(LcDataComponents.ITEM_SKILLS.get(), ItemSkills.EMPTY);
		ItemSkillEntry match = null;
		for (var entry : defaults.innate()) {
			if (entry.logic().equals(skill.id())) {
				if (match != null) {
					return null;
				}

				match = entry;
			}
		}

		return match;
	}

	private static @Nullable ItemSkillEntry installedBinding(Player player, IEgoWeapon weapon, InteractionHand hand, IEntitySkill<?> skill) {
		var entry = boundEntry(weapon, skill);
		if (entry == null) {
			return null;
		}

		var installed = player.getItemInHand(hand).getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY).find(entry.id());
		return installed.filter(candidate -> candidate.logic().equals(entry.logic())
				&& (!(skill instanceof ConfiguredSkill<?> configured) || configured.entry() == null || entry.equals(candidate)))
				.orElse(null);
	}

	static boolean cast(Player player, IEgoWeapon weapon, InteractionHand hand, IEntitySkill<?> skill) {
		var entry = installedBinding(player, weapon, hand, skill);
		return entry != null && castEntry(player, weapon, hand, entry.id());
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
	static boolean castDefenseEntry(Player player, IEgoWeapon weapon, InteractionHand hand, Identifier id) {
		var session = player.getData(LcAttachmentTypes.ITEM_OPERATIONS).sessions().get(ItemOperationState.key(hand, ItemOperation.USE));
		if (session == null || !session.consumeDefensePress()) {
			return true;
		}
		return castEntry(player, weapon, hand, id);
	}

	static boolean castEntry(Player player, IEgoWeapon weapon, InteractionHand hand, Identifier id) {
		var stack = player.getItemInHand(hand);
		var source = new WeaponSkillSource(weapon, hand, stack);
		if (!source.valid(player)) {
			return false;
		}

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
		var request = new EntitySkillCastRequest<>((IEntitySkill<Player>) resolved.get(), null, null, source, operations.processingInput);
		if (!EntitySkillUtil.canRequest(player, request) || !EntitySkillUtil.cast(player, request).started()) {
			return false;
		}
		approach(player, weapon, resolved.get());
		return true;
	}

	private static void approach(Player player, IEgoWeapon weapon, IEntitySkill<?> skill) {
		var operations = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		if (!player.level().isClientSide() && operations.processingInput > 0 && operations.forward
				&& !weapon.attackDefinition().remote() && skill.logic().allowsMeleeApproach()
				&& (skill.isBasicAttack() || skill.logic() instanceof WeaponAttackSkill)) {
			MeleeApproachUtil.approach(player, weapon);
		}
	}
}
