package org.unitego.lobecorp.util.item.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;
import org.unitego.lobecorp.util.entity.damage.ContinuousDamageUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponBurstEffect;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponPattern;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponDamageContext;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public class EgoWeaponEventUtil {
	public static boolean isNativeCandidate(DamageSource source) {
		if (source.lobecorp$isAdditionalDamage() || source.lobecorp$getDamageBatch() != null
				|| source.is(EgoEquipmentTags.MANAGED_ATTACK) || ContinuousDamageUtil.isContinuous(source)
				|| !(source.getEntity() instanceof LivingEntity) || source.getDirectEntity() instanceof Projectile
				|| !(source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.PLAYER_ATTACK))) {
			return false;
		}

		var stack = source.getWeaponItem();
		return stack != null && IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon;
	}

	public static void incoming(LivingIncomingDamageEvent event) {
		var source = event.getSource();
		if (!(event.getEntity().level() instanceof ServerLevel level) || !isNativeCandidate(source)) {
			return;
		}

		var attacker = (LivingEntity) source.getEntity();
		var stack = source.getWeaponItem();
		var weapon = IEgoWeapon.require(stack.getItem());
		if (!weapon.canUse(attacker, stack)) {
			event.setCanceled(true);
			return;
		}
		if (!(attacker instanceof Player)) {
			EgoWeaponUtil.beginCombat(attacker, weapon);
		}
		var plan = weapon.plan(attacker, event.getAmount(), stack);
		var context = new EgoWeaponDamageContext(weapon, plan, event.getAmount(), stack);
		source.lobecorp$setEquipmentAttack(context);
		context.capture(event.getEntity());
		float base = event.getAmount() > 0 ? plan.damage().getFirst() : event.getAmount();
		var parts = EgoWeaponUtil.damageParts(attacker, weapon, context.stack(), base, plan.channels(), 1);
		var first = parts.getFirst();
		MultiDamageUtil.color(source, first.color());
		source.lobecorp$add(EgoEquipmentTags.NATIVE_ATTACK);
		if (plan.damage().size() > 1) {
			source.addBypassesCooldow();
		}
		if (parts.size() > 1) {
			source.lobecorp$setDamageBatch(new MultiDamageUtil.Batch(level, parts.subList(1, parts.size()),
					event.getEntity() instanceof Player), false);
		}
		if (EgoWeaponUtil.indiscriminate(attacker, weapon)) {
			source.lobecorp$add(LcDamageTypeTags.CAN_HURT_ALLIES);
		}
		event.setAmount(first.amount());
	}

	private static void nativeHit(DamageSource source, LivingEntity target, float actual) {
		if (!source.is(EgoEquipmentTags.NATIVE_ATTACK) || !(source.getEntity() instanceof LivingEntity attacker)) {
			return;
		}
		var context = source.lobecorp$getEquipmentAttack();
		if (context == null || !context.firstHit(target)) {
			return;
		}
		EgoWeaponEffectUtil.hit(attacker, target, context.weapon(), actual);
		if (context.plan().damage().size() > 1 && attacker.level() instanceof ServerLevel level && target.isAlive()) {
			boolean alreadyDifficultyScaled = target instanceof Player && context.weapon().component(IWeaponPattern.class)
					.map(IWeaponPattern::followUpAmountsUseIncomingDamage).orElse(false);
			SkillVirtualEntities.add(new WeaponBurstEffect(level, attacker, target, context.weapon(),
					context.plan(), context.stack(), InteractionHand.MAIN_HAND, alreadyDifficultyScaled));
		}
	}

	public static void hurt(LivingDamageEvent.Post event) {
		var entity = event.getEntity();
		if (entity.level().isClientSide()) {
			return;
		}
		EgoWeaponUtil.hurtRecovery(entity).ifPresent(component -> component.health(entity, event.getHealthDamage()));
		if (event.getHealthDamage() > 0) {
			var context = event.getSource().lobecorp$getEquipmentAttack();
			float actual = context == null ? event.getHealthDamage() : context.actualHealthDamage(entity, event.getHealthDamage());
			nativeHit(event.getSource(), entity, actual);
		}
	}

	public static void resourceChanged(LivingResourceChangeEvent event) {
		if (event.getEntity().level().isClientSide() || event.getSource() == null || event.getNewValue() >= event.getOldValue()) {
			return;
		}
		var entity = event.getEntity();
		float lost = event.getOldValue() - event.getNewValue();
		EgoWeaponUtil.hurtRecovery(entity).ifPresent(component -> component.resource(entity, event.getDamageType(), lost));
		nativeHit(event.getSource(), entity, lost);
	}
}
