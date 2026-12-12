package org.unitego.lobecorp.world.entity.skill.effect.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.entity.skill.weapon.WeaponAimSkill;
import org.unitego.lobecorp.world.entity.state.EntityStateHandle;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;
import org.unitego.lobecorp.world.entity.state.EntityStates;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponUseState;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.operation.WeaponNativeAttack;

import java.util.Optional;

public interface WeaponSkillEffects {
	TypedDataKey<EntityStateHandle> MOVE_LOCK = TypedDataKey.create();
	TypedDataKey<EntityStateHandle> SLOT_LOCK = TypedDataKey.create();
	TypedDataKey<EntityStateHandle> DROP_LOCK = TypedDataKey.create();

	static boolean apply(EntitySkillRuntime<?> runtime, SkillFact fact, double amount) {
		if (!(runtime.owner() instanceof Player player) || runtime.weaponSource() == null) {
			return false;
		}
		switch (fact.kind()) {
			case "started" -> start(player, runtime);
			case "activate" -> attack(player, runtime);
			case "ended", "cancelled" -> clear(player, runtime);
			case "contact" -> {
				if (!player.level().isClientSide() && fact.target() instanceof LivingEntity target) {
					var source = runtime.weaponSource();
					return EgoWeaponUtil.damageOnContact(player, target, source.weapon(),
							(float) (HandAttackAttributeUtil.damage(player, source.hand()) * amount), true, source.stack(), fact.contact());
				}
				return false;
			}
			default -> {
			}
		}
		return true;
	}

	private static void start(Player player, EntitySkillRuntime<?> runtime) {
		boolean customized = runtime.skill() instanceof ConfiguredSkill<?> configured
				&& configured.entry() != null && configured.entry().parameters().isPresent();
		if (customized) {
			EntitySkillUtil.setCooldown(player, runtime.skill(), runtime.skill().cooldownTicks());
		} else {
			runtime.setTicksLeft(0);
			if (!player.level().isClientSide()) {
				if (!runtime.usesMeleeControls() && runtime.getData(MOVE_LOCK) == null) {
					runtime.setData(MOVE_LOCK, EntityStates.push(player, EntityStateTypes.BLOCK_MOVE_INPUT, true));
				}
				if (runtime.getData(SLOT_LOCK) == null) {
					runtime.setData(SLOT_LOCK, EntityStates.push(player, EntityStateTypes.BLOCK_SLOT_SWITCH, true));
				}
				if (runtime.getData(DROP_LOCK) == null) {
					runtime.setData(DROP_LOCK, EntityStates.push(player, EntityStateTypes.BLOCK_ITEM_DROP, true));
				}
			}
		}
	}

	private static void attack(Player player, EntitySkillRuntime<?> runtime) {
		var source = runtime.weaponSource();
		if (player.level().isClientSide()) {
			player.swing(source.hand());
			return;
		}
		if (!(player.level() instanceof ServerLevel level) || !source.valid(player)) {
			return;
		}
		var weapon = source.weapon();
		if (weapon.attackDefinition() instanceof RangedAttackDefinition ranged) {
			EgoWeaponUtil.beginCombat(player, weapon);
			ContinuousDamages.report(player, DamageActions.ATTACK, "", 1);
			ranged.shoot(level, player, weapon, source.hand(), source.stack(), HandAttackAttributeUtil.damage(player, source.hand()));
			CombatPresentationPayload.send(level, Kind.RANGED_FIRE, player.blockPosition().getCenter(),
					Item.getId(source.stack().getItem()));
			for (var active : EntitySkillUtil.getActiveSkills(player)) {
				if (active.skill().logic() instanceof WeaponAimSkill && active.weaponSource() != null
						&& active.weaponSource().hand() == source.hand()) {
					WeaponAimSkill.refresh(player, active);
				}
			}
			return;
		}
		double range = weapon.attackDefinition().range();
		var origin = player.getEyePosition();
		var end = player.pick(range, 1, false).getLocation();
		var hit = ProjectileUtil.getEntityHitResult(player, origin, end,
				player.getBoundingBox().expandTowards(end.subtract(origin)).inflate(1),
				entity -> entity instanceof LivingEntity target && EgoWeaponUtil.accepts(player, target, weapon),
				range * range);
		if (hit == null) {
			EgoWeaponUtil.performMelee(player, null, weapon, source.hand(), source.stack());
		} else {
			WeaponNativeAttack.run(player, hit.getEntity());
		}
	}

	private static void clear(Player player, EntitySkillRuntime<?> runtime) {
		release(runtime, MOVE_LOCK);
		release(runtime, SLOT_LOCK);
		release(runtime, DROP_LOCK);
		if (!player.level().isClientSide()) {
			var source = runtime.weaponSource();
			var state = player.getData(LcAttachmentTypes.WEAPON_USE);
			if (state.get(source.hand()).filter(charge -> charge.mode() == WeaponUseState.Mode.PENDING).isPresent()) {
				player.setData(LcAttachmentTypes.WEAPON_USE, state.with(source.hand(), Optional.empty()));
			}
		}
	}

	private static void release(EntitySkillRuntime<?> runtime, TypedDataKey<EntityStateHandle> key) {
		var handle = runtime.removeData(key);
		if (handle != null) {
			handle.remove();
		}
	}
}
