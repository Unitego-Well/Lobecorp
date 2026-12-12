package org.unitego.lobecorp.client.item;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.registry.animation.CannedEnkephalinAnimationDefinitions;
import org.unitego.lobecorp.registry.sound.EnkephalinSoundEvents;
import org.unitego.lobecorp.registry.world.item.FoodItems;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class CannedEnkephalinSounds {
	private static final List<Marker> MARKERS = List.of(
			new Marker(0.625, EnkephalinSoundEvents.OPEN::get),
			new Marker(1.7083, EnkephalinSoundEvents.DRINK::get),
			new Marker(1.9583, EnkephalinSoundEvents.DRINK::get),
			new Marker(2.2083, EnkephalinSoundEvents.DRINK::get),
			new Marker(2.5417, EnkephalinSoundEvents.DRINK_UP::get),
			new Marker(3.2917, () -> SoundEvents.PLAYER_BURP));
	private static final Map<UUID, Integer> NEXT = new HashMap<>();

	private CannedEnkephalinSounds() {
	}

	public static void tick(ClientLevel level) {
		var active = new HashSet<UUID>();
		for (var snapshot : LcClientAnimations.snapshots()) {
			boolean right = snapshot.definitionId().equals(CannedEnkephalinAnimationDefinitions.RIGHT.id());
			if (!right && !snapshot.definitionId().equals(CannedEnkephalinAnimationDefinitions.LEFT.id())) {
				continue;
			}
			if (!(level.getEntity(snapshot.ownerEntityId()) instanceof Player player) || !usingCan(player, right)) {
				continue;
			}

			var id = snapshot.instanceId();
			active.add(id);
			double time = LcClientAnimations.animationTime(id, 0);
			Integer next = NEXT.get(id);
			int index = next == null ? 0 : next;
			while (index < MARKERS.size() && MARKERS.get(index).seconds() <= time) {
				var marker = MARKERS.get(index++);
				if (next != null && !snapshot.paused()) {
					level.playLocalSound(player.getX(), player.getY(), player.getZ(), marker.sound().get(), SoundSource.PLAYERS, 1, 1, false);
				}
			}
			NEXT.put(id, index);
		}
		NEXT.keySet().retainAll(active);
	}

	private static boolean usingCan(Player player, boolean right) {
		if (!player.isUsingItem()) {
			return false;
		}
		var hand = player.getUsedItemHand();
		var stack = player instanceof LocalPlayer ? player.getUseItem() : player.getItemInHand(hand);
		if (!stack.is(FoodItems.CANNED_ENKEPHALIN.get())) {
			return false;
		}
		var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		return (arm == HumanoidArm.RIGHT) == right;
	}

	public static void clear() {
		NEXT.clear();
	}

	private record Marker(double seconds, Supplier<SoundEvent> sound) {
	}
}
