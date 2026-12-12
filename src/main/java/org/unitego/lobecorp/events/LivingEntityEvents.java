package org.unitego.lobecorp.events;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.damage.ILcDamageContextHolder;
import org.unitego.lobecorp.world.containment.FacilitySpecialEvents;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.config.server.ContainmentConfig;
import org.unitego.lobecorp.conductor.control.ConductorController;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.event.damage.LivingResourceChangeEvent;
import org.unitego.lobecorp.network.tc.ConductorSnapshotPayload;
import org.unitego.lobecorp.network.tc.damage.PlayerDamageFilterPayload;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.EntityGrabUtil;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.util.entity.damage.*;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.MeleeControlUtil;
import org.unitego.lobecorp.world.entity.skill.weapon.MimicrySkill;
import org.unitego.lobecorp.util.entity.virtue.VirtueUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEventUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.containment.work.WorkSessions;
import org.unitego.lobecorp.world.entity.EntityCorpse;
import org.unitego.lobecorp.world.entity.combat.CombatEvents;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.skill.IEntitySkillAccess;
import org.unitego.lobecorp.world.entity.state.EntityStateSync;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeRuntime;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.animation.LcHeldWeaponAnimations;
import org.unitego.lobecorp.world.item.component.WarpAnchor;
import org.unitego.lobecorp.world.item.tool.WarpAnchorItem;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class LivingEntityEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event) {
		ContainmentEvents.onDeath(event);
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
	public static void onLivingHeal(LivingHealEvent event) {
		if (!event.getEntity().level().isClientSide()) {
			event.setAmount(EgoCurioUtil.healing(event.getEntity(), event.getAmount()));
		}
	}

	@SubscribeEvent
	public static void onResourceChange(LivingResourceChangeEvent event) {
		DamageParticles.onResourceChanged(event);
		ResourceRecoveryUtil.changed(event);
		ResourceBreakUtil.changed(event);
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
			ResourceRecoveryUtil.tick(livingEntity);
			ResourceBreakUtil.tick(livingEntity);
			LcShieldUtil.tick(livingEntity);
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
			EntityGrabUtil.tick(livingEntity);
			var states = livingEntity.getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES);
			if (states != null && states.takeDirty()) {
				EntityStateSync.send(livingEntity, states);
			}
		} else if (!event.getEntity().level().isClientSide()) {
			LcServerAnimations.tick(event.getEntity());
		}
	}

	@SubscribeEvent
	public static void onLivingDamage(LivingDamageEvent.Pre event) {
		if (event.getSource().is(LcDamageTypes.SOUL_COMPENSATION)) {
			return;
		}

		var context = ((ILcDamageContextHolder) event).lobecorp$getDamageContext();
		boolean resourceOnly = context != null && context.resourceOnly();
		float healthDamage = resourceOnly ? 0 : event.getNewDamage();
		if (EgoCurioUtil.avoidsHealthDamage(event.getEntity(), healthDamage)) {
			healthDamage = 0;
			if (!resourceOnly) {
				event.setNewDamage(healthDamage);
			}
		}

		if (event.getEntity() instanceof Sweeper sweeper) {
			sweeper.markCombat();
			float remainingDamage = sweeper.absorbDamageWithBiomass(healthDamage);
			if (!resourceOnly) {
				event.setNewDamage(remainingDamage);
			}

			if (remainingDamage <= 0.0F && event.getSource().getEntity() instanceof LivingEntity attacker) {
				sweeper.trySetAttackTargetFromDamage(attacker);
			}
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
		if (healthDamage > 0) {
			ResourceRecoveryUtil.onDamage(event.getEntity());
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
		if (compensation) {
			if (healthDamage > 0) {
				PlayerDamageFilterPayload.send(event.getEntity(), LcDamageType.THE_SOUL);
			}
		} else if ((context == null || !context.resourceOnly()) && DamageParticles.healthAndAbsorption(event) > 0) {
			var color = context == null ? LcDamageType.PHYSICS : context.color();
			PlayerDamageFilterPayload.send(event.getEntity(), color);
		}
		FacilitySpecialEvents.retaliate(event);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void settleDamagePost(LivingDamageEvent.Post event) {
		var context = ((ILcDamageContextHolder) event).lobecorp$getDamageContext();
		if (context != null) {
			context.settleSoul(event.getEntity(), event.getSource());
		}
		MultiDamageUtil.followUp(event.getEntity(), event.getSource());
	}

	@SubscribeEvent
	public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
		if (event.getSource().is(LcDamageTypes.SOUL_COMPENSATION)) {
			LcDamageUtil.incoming(event);
			return;
		}

		LivingEntity entity = event.getEntity();
		if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != entity
				&& ResourceBreakUtil.preventsCombat(attacker)
				&& (event.getSource().getDirectEntity() == attacker || event.getSource().getDirectEntity() instanceof Projectile)) {
			event.setCanceled(true);
			return;
		}
		EgoWeaponEventUtil.incoming(event);
		if (HordeParticipant.isEvent(entity) && HordeParticipant.get(entity).fading()) {
			event.setCanceled(true);
			return;
		}
		float multiplier = (float) entity.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER);
		if (event.getSource().getEntity() instanceof LivingEntity attacker) {
			multiplier *= ResourceBreakUtil.outgoingMultiplier(attacker);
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

		if (entity instanceof ServerPlayer serverPlayer) {
			WorkSessions.leaveLevel(serverLevel, serverPlayer);
		}

		HordeRuntime.get(serverLevel.getServer()).leave(entity);
		if (entity instanceof Player player) {
			var used = player.getUseItem();
			if (used.getItem() instanceof WarpAnchorItem
					&& used.getOrDefault(LcDataComponents.WARP_ANCHOR.get(), WarpAnchor.EMPTY).chargeOrigin().isPresent()) {
				player.stopUsingItem();
			}
			LcHeldWeaponAnimations.clear(player);
		}

		if (entity instanceof LivingEntity living) {
			CombatUtil.clearRuntime(living);
			EntitySkillUtil.clearRuntimeState(living);
			EntityGrabUtil.clear(living);
		}

		ConductorData data = ConductorData.get(serverLevel.getServer());

		if (entity instanceof Mob leaving && data.unit(leaving.getUUID()) != null) {
			boolean permanent = entity.getRemovalReason() == Entity.RemovalReason.KILLED
					|| entity.getRemovalReason() == Entity.RemovalReason.DISCARDED;
			ConductorController.stop(leaving);
			data.detach(leaving, permanent);

			if (permanent) {
				ConductorSnapshotPayload.sendAll(serverLevel.getServer(), data);
			}
		}

		boolean suppressCorpse = ContainmentEvents.confirmDeath(serverLevel, entity);
		if (entity.getRemovalReason() != Entity.RemovalReason.KILLED || suppressCorpse) {
			return;
		}

		if (entity instanceof EntityCorpse<?>) {
			return;
		}

		if (!(entity instanceof Mob _)) {
			return;
		}

		serverLevel.addFreshEntity(EntityCorpse.createCorpse(entity));
	}
}
