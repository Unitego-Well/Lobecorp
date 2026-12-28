package org.unitego.lobecorp.world.item.animation;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.unitego.lobecorp.Lobecorp;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.registry.animation.CannedEnkephalinAnimationDefinitions;
import org.unitego.lobecorp.registry.world.item.FoodItems;

import java.util.IdentityHashMap;
import java.util.Map;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class CannedEnkephalinAnimation {
	private static final Map<ServerPlayer, LcAnimationInstance> PLAYING = new IdentityHashMap<>();

	@SubscribeEvent
	public static void begin(LivingEntityUseItemEvent.Start event) {
		if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(FoodItems.CANNED_ENKEPHALIN.get())) {
			play(player, player.getMainHandItem() == event.getItem() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
		}
	}

	private static void play(ServerPlayer player, InteractionHand hand) {
		stop(player);
		var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		var definition = arm == HumanoidArm.RIGHT ? CannedEnkephalinAnimationDefinitions.RIGHT : CannedEnkephalinAnimationDefinitions.LEFT;
		var instance = LcServerAnimations.play(player, definition);
		if (instance != null && !instance.isStopped()) {
			PLAYING.put(player, instance);
		}
	}

	public static void stop(ServerPlayer player) {
		var instance = PLAYING.remove(player);
		if (instance != null) {
			instance.stop();
		}
	}

	public static void tick(LcAnimationContext context) {
		if (!(context.sourceEntity() instanceof ServerPlayer player) || !player.isUsingItem()
				|| !player.getUseItem().is(FoodItems.CANNED_ENKEPHALIN.get())) {
			context.instance().stop();
		}
	}

	public static void finish(LcAnimationInstance instance) {
		if (instance.sourceEntity() instanceof ServerPlayer player) {
			PLAYING.remove(player, instance);
		}
	}
}
