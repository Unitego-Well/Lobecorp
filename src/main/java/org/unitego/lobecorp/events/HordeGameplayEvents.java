package org.unitego.lobecorp.events;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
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
	@SubscribeEvent(priority = EventPriority.LOWEST)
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
		HordeRuntime.stopping(event.getServer());
	}
}
