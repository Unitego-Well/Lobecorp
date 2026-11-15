package org.unitego.lobecorp.util.item.equipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.equipment.IEquipmentDamageSource;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;
import org.unitego.lobecorp.util.entity.damage.ContinuousDamageUtil;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.WeaponBurstEffect;
import org.unitego.lobecorp.world.item.equipment.EgoWeaponDamageContext;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

public class EgoEquipmentEventUtil {
	public static void incoming(LivingIncomingDamageEvent event) {
		if (event.getEntity().level().isClientSide() || event.getSource().is(EgoEquipmentTags.MANAGED_ATTACK)
				|| ContinuousDamageUtil.isContinuous(event.getSource()) || !(event.getSource().getEntity() instanceof LivingEntity attacker)
				|| !(event.getSource().is(DamageTypes.MOB_ATTACK) || event.getSource().is(DamageTypes.PLAYER_ATTACK)
				|| event.getSource().getDirectEntity() instanceof Projectile)) {
			return;
		}
		var stack = event.getSource().getWeaponItem();
		if (stack == null || !(stack.getItem() instanceof IEgoWeapon weapon)) {
			return;
		}
		if (!weapon.canUse(attacker, stack)) {
			event.setCanceled(true);
			return;
		}
		var bridge = (IEquipmentDamageSource) event.getSource();
		var context = bridge.lobecorp$getEquipmentAttack();
		if (context == null) {
			if (!(attacker instanceof Player)) {
				EgoEquipmentUtil.beginCombat(attacker, weapon);
			}
			context = new EgoWeaponDamageContext(weapon, weapon.plan(attacker, event.getAmount(), stack), event.getAmount(), stack);
			bridge.lobecorp$setEquipmentAttack(context);
		}
		context.capture(event.getEntity());
		if (context.plan().damage().size() > 1) {
			event.getSource().addBypassesCooldow();
		}
		for (var type : LcDamageType.values()) {
			event.getSource().lobecorp$removeLcDamageType(type);
		}
		context.plan().channels().forEach(event.getSource()::lobecorp$addLcDamageType);
		event.getSource().lobecorp$add(EgoEquipmentTags.NATIVE_ATTACK);
		float amount = EgoEquipmentUtil.modifiedDamage(attacker, weapon, context.stack(), event.getAmount() * context.scale());
		if (EgoEquipmentUtil.indiscriminate(attacker, weapon)) {
			event.getSource().lobecorp$add(LcDamageTypeTags.CAN_HURT_ALLIES);
		}
		event.setAmount(amount);
	}

	private static void nativeHit(DamageSource source, LivingEntity target, float actual) {
		if (!source.is(EgoEquipmentTags.NATIVE_ATTACK) || !(source.getEntity() instanceof LivingEntity attacker)) {
			return;
		}
		var context = ((IEquipmentDamageSource) source).lobecorp$getEquipmentAttack();
		if (context == null || !context.firstHit(target)) {
			return;
		}
		EgoWeaponEffectUtil.hit(attacker, target, context.weapon(), actual);
		if (context.plan().damage().size() > 1 && attacker.level() instanceof ServerLevel level && target.isAlive()) {
			SkillVirtualEntities.add(new WeaponBurstEffect(level, attacker, target, context.weapon(),
					context.plan().amounts(), context.plan().channels()));
		}
	}

	public static void hurt(LivingDamageEvent.Post event) {
		var entity = event.getEntity();
		if (entity.level().isClientSide()) {
			return;
		}
		EgoEquipmentUtil.hurtRecovery(entity).ifPresent(component -> component.health(entity, event.getHealthDamage()));
		if (event.getHealthDamage() > 0) {
			var context = ((IEquipmentDamageSource) event.getSource()).lobecorp$getEquipmentAttack();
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
		EgoEquipmentUtil.hurtRecovery(entity).ifPresent(component -> component.resource(entity, event.getDamageType(), lost));
		nativeHit(event.getSource(), entity, lost);
	}
}
