package org.unitego.lobecorp.client.item.operation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.client.visual.input.PlayerInteractionControl;
import org.unitego.lobecorp.network.ts.item.ItemOperationPayload;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.effect.StunMobEffect;
import org.unitego.lobecorp.world.item.operation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemOperationInput {
	private static final Map<Integer, Active> ACTIVE = new HashMap<>();
	private static long nextSequence = 1;
	private static long nextInput = 1;
	private static LocalPlayer sessionPlayer;

	public static boolean attack() {
		return press(ItemOperation.ATTACK);
	}

	public static boolean use(boolean use) {
		return use && press(ItemOperation.USE);
	}

	public static void tick() {
		var minecraft = Minecraft.getInstance();
		if (sessionPlayer != minecraft.player) {
			ACTIVE.clear();
			sessionPlayer = minecraft.player;
		}
		if (minecraft.player == null) {
			return;
		}
		for (var entry : List.copyOf(ACTIVE.entrySet())) {
			var active = entry.getValue();
			boolean down = active.operation == ItemOperation.ATTACK
					? minecraft.options.keyAttack.isDown() : minecraft.options.keyUse.isDown();
			boolean valid = available() && ItemHands.canUse(minecraft.player, active.hand)
					&& minecraft.player.getItemInHand(active.hand) == active.stack;
			long held = minecraft.player.tickCount - active.startedAt;
			if (!valid || !down) {
				if (valid && !active.binding.immediate() && !active.longFired) {
					send(active, ItemOperationPhase.SHORT_PRESS);
				}
				send(active, valid ? ItemOperationPhase.RELEASE : ItemOperationPhase.CANCEL);
				ACTIVE.remove(entry.getKey());
			} else {
				if (!active.longFired && active.binding.longPressTicks() > 0 && held >= active.binding.longPressTicks()) {
					active.longFired = true;
					send(active, ItemOperationPhase.LONG_PRESS);
				}
				if (active.binding.repeatTicks() > 0 && held >= active.nextRepeat) {
					active.nextRepeat = held + active.binding.repeatTicks();
					send(active, ItemOperationPhase.REPEAT);
				}
				if (minecraft.player.tickCount - active.lastSent >= 10) {
					send(active, ItemOperationPhase.KEEP_ALIVE);
					active.lastSent = minecraft.player.tickCount;
				}
			}
		}
		ItemOperations.tick(minecraft.player);
	}

	private static boolean available() {
		var minecraft = Minecraft.getInstance();
		return minecraft.player != null && minecraft.level != null && !minecraft.isPaused() && minecraft.isWindowActive()
				&& minecraft.screen == null && minecraft.player.isAlive() && !minecraft.player.isSpectator()
				&& !PlayerInteractionControl.keyboardBlocked() && !PlayerInteractionControl.mouseBlocked()
				&& !StunMobEffect.preventsActions(minecraft.player);
	}

	private static boolean press(ItemOperation operation) {
		if (!available()) {
			return false;
		}
		var player = Minecraft.getInstance().player;
		if (sessionPlayer != player) {
			ACTIVE.clear();
			sessionPlayer = player;
		}
		boolean consumed = false;
		for (var hand : InteractionHand.values()) {
			if (!ItemHands.canUse(player, hand)) {
				continue;
			}

			var stack = player.getItemInHand(hand);
			if (!(stack.getItem() instanceof IItemOperations item)) {
				continue;
			}
			var binding = item.operation(stack, operation, hand);
			if (binding == null) {
				continue;
			}
			consumed = true;
			int key = ItemOperationState.key(hand, operation);
			if (!ACTIVE.containsKey(key)) {
				var active = new Active(hand, operation, stack, nextSequence++, player.tickCount,
						binding);
				ACTIVE.put(key, active);
				send(active, ItemOperationPhase.PRESS);
			}
		}
		return consumed;
	}

	private static void send(Active active, ItemOperationPhase phase) {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		var source = active.stack.get(LcDataComponents.WEAPON_SOURCE_ID);
		if (source == null) {
			return;
		}
		var input = new ItemOperationPayload(active.hand, active.operation, phase, active.sequence,
				nextInput++, source, player.isShiftKeyDown(), Minecraft.getInstance().options.keyUp.isDown(),
				player.getXRot(), player.getYRot());
		ItemOperations.enqueue(player, input);
		ClientPacketDistributor.sendToServer(input);
	}

	private static class Active {
		private final InteractionHand hand;
		private final ItemOperation operation;
		private final ItemStack stack;
		private final long sequence;
		private final long startedAt;
		private final ItemOperationBinding binding;
		private boolean longFired;
		private long nextRepeat;
		private long lastSent;

		private Active(InteractionHand hand, ItemOperation operation, ItemStack stack, long sequence, long time,
		               ItemOperationBinding binding) {
			this.hand = hand;
			this.operation = operation;
			this.stack = stack;
			this.sequence = sequence;
			this.startedAt = time;
			this.binding = binding;
			this.nextRepeat = Math.max(1, binding.repeatTicks());
			lastSent = time;
		}
	}
}
