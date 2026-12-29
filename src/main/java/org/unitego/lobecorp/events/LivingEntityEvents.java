package org.unitego.lobecorp.events;

import org.unitego.seedoflight.api.combat.CombatShields;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.seedoflight.api.combat.ResourceBreaks;
import org.unitego.seedoflight.api.combat.ResourceDamageEvent.Resource;
import org.unitego.seedoflight.api.combat.CombatResources;
import org.unitego.seedoflight.api.combat.DamageFlash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.damage.ILcDamageContextHolder;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.damage.*;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.MeleeControlUtil;
import org.unitego.lobecorp.world.entity.skill.weapon.MimicrySkill;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillAccess;
import org.unitego.lobecorp.world.entity.state.EntityStateSync;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeRuntime;
import org.unitego.lobecorp.world.item.animation.LcHeldWeaponAnimations;
import org.unitego.containment.WarpAnchor;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class LivingEntityEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event) {
		HordeGameplayEvents.onDeath(event);
	}

	@SubscribeEvent
	public static void onPlayerClone(PlayerEvent.Clone event) {
		double deathPenalty = event.isWasDeath() ? ContainmentConfig.DEATH_ATTRIBUTE_PENALTY.get() : 0;
		for (var type : VirtueType.values()) {
			var old = event.getOriginal().getAttribute(type.attribute());
			var next = event.getEntity().getAttribute(type.attribute());
			if (old != null && next != null) {
				next.setBaseValue(old.getBaseValue());
				for (var modifier : old.getPermanentModifiers()) {
					next.addOrReplacePermanentModifier(modifier);
				}
				if (deathPenalty > 0) {
					Virtues.addBasePoints(event.getEntity(), type, -old.getBaseValue() * deathPenalty);
				}
			}
		}

		VirtueUtil.refresh(event.getEntity());
	}

	@SubscribeEvent
	public static void onResourceChange(LivingResourceChangeEvent event) {
		DamageParticles.onResourceChanged(event);
		var entity = event.getEntity();
		if (!entity.level().isClientSide()) {
			var resource = event.getDamageType() == LcDamageType.SPIRIT ? Resource.SPIRIT : Resource.SOUL;
			if (event.getNewValue() < event.getOldValue()) {
				if (event.getSource() == null) {
					CombatResources.pauseRecovery(entity, resource);
				} else {
					CombatResources.pauseRecovery(entity);
				}
			}
			var context = LcDamageUtil.context(entity.lobecorp$getDamageContainer());
			ResourceBreaks.changed(entity, resource, context != null && context.ownsSoulEvent(event) ? context::addHealthLoss : null);
		}
		EgoCurioUtil.resourceChanged(event);
		EgoWeaponEventUtil.resourceChanged(event);
		if (event.getSource() != null && event.getNewValue() < event.getOldValue()
				&& !ContinuousDamageUtil.isContinuous(event.getSource())) {
			ContinuousDamages.report(event.getEntity(),
					DamageActions.HURT, "", 1);
		}
	}

	@SubscribeEvent
	public static void onLivingKnockBack(LivingKnockBackEvent event) {
		if (event.getEntity().lobecorp$isShieldBlocked()) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onEntityTick(EntityTickEvent.Post event) {
		if (event.getEntity() instanceof LivingEntity clientEntity && clientEntity.level().isClientSide()) {
			EntitySkillUtil.tickClient(clientEntity);
			return;
		}
		if (event.getEntity() instanceof LivingEntity livingEntity && !livingEntity.level().isClientSide()) {
			if (HordeParticipant.isEvent(livingEntity) && HordeParticipant.get(livingEntity).fading()) {
				return;
			}
			ContinuousDamageUtil.tick(livingEntity);
			if (livingEntity instanceof Player player) {
				ItemOperations.refreshSources(player);
			}
			EgoWeaponUtil.tick(livingEntity);
			LcDamageUtil.refreshResources(livingEntity);
			IEntitySkillAccess access = IEntitySkillAccess.get(livingEntity);

			if (access != null) {
				access.tick();
			} else {
				EntitySkillUtil.tick(livingEntity);
			}
			if (livingEntity instanceof Player player) {
				ItemOperations.tick(player);
			}

			MeleeControlUtil.tick(livingEntity);
			LcServerAnimations.tick(livingEntity);
			var states = livingEntity.getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES);
			if (states != null && states.takeDirty()) {
				EntityStateSync.send(livingEntity, states);
			}
		} else if (!event.getEntity().level().isClientSide()) {
			LcServerAnimations.tick(event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onShieldBlock(LivingShieldBlockEvent event) {
		LcDamageUtil.shieldBlock(event);
	}

	@SubscribeEvent
	public static void onLivingDamagePost(LivingDamageEvent.Post event) {
		var context = ((ILcDamageContextHolder) event).lobecorp$getDamageContext();
		boolean compensation = event.getSource().is(LcDamageTypes.SOUL_COMPENSATION);
		float healthDamage = compensation && context != null ? context.healthLoss() : event.getHealthDamage();
		CombatEvents.onDamagePost(event);
		if (compensation && event.getHealthDamage() == 0 && healthDamage > 0) {
			CombatResources.pauseRecovery(event.getEntity());
		}

		if (!compensation) {
			EgoWeaponEventUtil.hurt(event);
		}
		if (!ContinuousDamageUtil.isContinuous(event.getSource())) {
			if (healthDamage > 0) {
				ContinuousDamages.report(event.getEntity(),
						DamageActions.HURT, "", 1);
			}
			if (!compensation && !event.getSource().lobecorp$isAdditionalDamage()
					&& event.getSource().getEntity() instanceof LivingEntity attacker && !(attacker instanceof Player)) {
				ContinuousDamages.report(attacker,
						DamageActions.ATTACK, "", 1);
			}
		}
		if (healthDamage > 0 && event.getEntity().level() instanceof ServerLevel level) {
			HordeRuntime.get(level.getServer()).engage(event.getEntity(), event.getSource().getEntity());
			if (event.getSource().getEntity() instanceof LivingEntity attacker) {
				HordeRuntime.get(level.getServer()).engage(attacker, event.getEntity());
			}
		}
		DamageParticles.onDamage(event);
		if (context != null && !compensation && !context.resourceOnly() && DamageParticles.healthAndAbsorption(event) > 0) {
			DamageFlash.send(event.getEntity(), context.color().filterMask());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void settleDamagePost(LivingDamageEvent.Post event) {
		var context = ((ILcDamageContextHolder) event).lobecorp$getDamageContext();
		if (context != null) {
			context.settleSoul(event.getEntity(), event.getSource());
		}
		MultiDamageUtil.followUp(event.getEntity(), event.getSource());
	}

	/// 在光之种按伤害来源分派前保护淡出成员，灵魂溢出的内部补偿仍由原流程结算。
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void protectFadingMember(LivingIncomingDamageEvent event) {
		var entity = event.getEntity();
		if (HordeParticipant.isEvent(entity) && HordeParticipant.get(entity).fading()
				&& !event.getSource().is(LcDamageTypes.SOUL_COMPENSATION)) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
		if (event.isCanceled() || CombatShields.resolved(event) || !LcDamageUtil.ownsIncoming(event)) {
			return;
		}
		if (event.getSource().is(LcDamageTypes.SOUL_COMPENSATION)) {
			LcDamageUtil.incoming(event);
			return;
		}

		LivingEntity entity = event.getEntity();
		if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != entity
				&& ResourceBreaks.preventsCombat(attacker)
				&& (event.getSource().getDirectEntity() == attacker || event.getSource().getDirectEntity() instanceof Projectile)) {
			event.setCanceled(true);
			return;
		}
		EgoWeaponEventUtil.incoming(event);
		if (event.isCanceled()) {
			return;
		}
		float multiplier = (float) entity.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER);
		if (event.getSource().getEntity() instanceof LivingEntity attacker) {
			multiplier *= ResourceBreaks.outgoing(attacker);
		}
		event.setAmount(event.getAmount() * multiplier);
		CombatEvents.onIncomingDamage(event);
		MimicrySkill.incoming(event);
		LcDamageUtil.incoming(event);
	}

	/// 实体离开世界时清理运行态，不限于死亡场景。
	@SubscribeEvent
	public static void onLivingDeath(EntityLeaveLevelEvent event) {
		Entity entity = event.getEntity();
		Level level = entity.level();
		VirtualEntities.unload(entity);

		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}

		HordeRuntime.get(serverLevel.getServer()).leave(entity);
		if (entity instanceof Player player) {
			var used = player.getUseItem();
			if (WarpAnchor.read(used).flatMap(WarpAnchor::origin).isPresent()) {
				player.stopUsingItem();
			}
			LcHeldWeaponAnimations.clear(player);
		}

		if (entity instanceof LivingEntity living) {
			CombatUtil.clearRuntime(living);
			EntitySkillUtil.clearRuntimeState(living);
		}
	}
}
