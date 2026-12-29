package org.unitego.lobecorp.events;

import org.jspecify.annotations.Nullable;
import org.unitego.containment.SweeperHorde;
import java.util.UUID;
import org.unitego.seedoflight.api.combat.Remains;
import org.unitego.containment.Sweeper;
import org.unitego.lobecorp.conductor.world.ConductorView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.encounter.Encounters;
import org.unitego.lobecorp.api.horde.Hordes;
import org.unitego.lobecorp.event.EntitySkillEvent;
import org.unitego.lobecorp.event.HordeStoppedEvent;
import org.unitego.lobecorp.util.horde.HordeCleanupUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponEffectUtil;
import org.unitego.lobecorp.world.horde.HordeParticipant;
import org.unitego.lobecorp.world.horde.HordeRuntime;
import org.unitego.lobecorp.world.horde.HordeSavedData;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class HordeGameplayEvents {
	private static final String TIMED_VICTIM = "lobecorp:horde_timed_victim";

	public static void registerHorde() {
		SweeperHorde.register(new SweeperHorde() {
			@Override
			public @Nullable UUID eventId(Sweeper member) {
				var participant = HordeParticipant.get(member);
				return participant.present() ? participant.eventUuid() : null;
			}

			@Override
			public @Nullable LivingEntity assignedTarget(Sweeper member) {
				return HordeParticipant.get(member).fading() ? null : HordeRuntime.assignedTarget(member);
			}

			@Override
			public void engage(Sweeper member, LivingEntity target) {
				if (member.level() instanceof ServerLevel level && !HordeParticipant.get(member).fading()) {
					HordeRuntime.get(level.getServer()).engage(member, target);
				}
			}

			@Override
			public void captured(Sweeper member, Remains remains) {
				markRemains(member, remains);
			}
		});
	}

	@SubscribeEvent
	public static void onCaptured(Remains.Captured event) {
		markRemains(event.source(), event.remains());
	}

	private static void markRemains(Mob source, Remains remains) {
		var participant = HordeParticipant.get(source);
		if (participant.present()) {
			HordeParticipant.set(remains, participant);
		}
		if (!participant.present() && HordeCleanupUtil.hasTimedCorpse(source)) {
			// 战区内的受害者只继承清理保护，不获得参战身份。
			remains.getPersistentData().putBoolean(TIMED_VICTIM, true);
		}
		if (participant.present() || remains.getPersistentData().getBooleanOr(TIMED_VICTIM, false)) {
			remains.expireAt(source.level().getGameTime() + HordeCleanupUtil.CORPSE_RETENTION_TICKS);
		}
	}

	@SubscribeEvent
	public static void onExpiring(Remains.Expiring event) {
		var remains = event.remains();
		if ((HordeParticipant.isEvent(remains) || remains.getPersistentData().getBooleanOr(TIMED_VICTIM, false))
				&& remains.level() instanceof ServerLevel level
				&& HordeRuntime.protectedFromCleanup(level, remains.getBoundingBox())) {
			event.setCanceled(true);
		}
	}

	public static void onDeath(LivingDeathEvent event) {
		if (!event.isCanceled() && event.getEntity().level() instanceof ServerLevel level) {
			ContinuousDamages.clear(event.getEntity());
			if (event.getSource().getEntity() instanceof LivingEntity killer) {
				EgoWeaponEffectUtil.killed(killer, event.getEntity(), event.getSource());
			}
			HordeCleanupUtil.markDeath(event.getEntity(), event.getSource().getEntity());
			HordeRuntime.get(level.getServer()).death(event.getEntity());
		}
	}

	@SubscribeEvent
	public static void onStarted(EntitySkillEvent.Started event) {
		if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level
				&& HordeParticipant.isEvent(mob)) {
			var ownerEvent = HordeSavedData.get(level.getServer()).events().get(HordeParticipant.get(mob).eventUuid());
			var profile = ownerEvent == null ? null : Hordes.profile(ownerEvent.profile());
			if (profile != null && profile.startsCombat(event.getSkill())) {
				HordeRuntime.get(level.getServer()).engage(mob, HordeRuntime.assignedTarget(mob));
			}
		}
	}

	@SubscribeEvent
	public static void onHordeStopped(HordeStoppedEvent event) {
		Encounters.finish(event.server(), event.instance());
	}

	@SubscribeEvent
	public static void onStopping(ServerStoppingEvent event) {
		ConductorView.clear();
		HordeRuntime.stopping(event.getServer());
	}
}
