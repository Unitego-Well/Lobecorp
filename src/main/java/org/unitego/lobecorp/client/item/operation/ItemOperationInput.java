package org.unitego.lobecorp.client.item.operation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.client.visual.input.PlayerInteractionControl;
import org.unitego.lobecorp.network.ts.item.ItemOperationPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.seedoflight.api.control.Stun;
import org.unitego.lobecorp.world.item.operation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ItemOperationInput {
	private static final Map<Integer, Active> ACTIVE = new LinkedHashMap<>();
	private static final List<InputEdge> WAITING_FOR_IDENTITY = new ArrayList<>();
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
		refresh(minecraft.player);
		if (minecraft.player == null) {
			return;
		}
		for (var entry : List.copyOf(ACTIVE.entrySet())) {
			var active = entry.getValue();
			boolean down = active.operation == ItemOperation.ATTACK
					? minecraft.options.keyAttack.isDown() : minecraft.options.keyUse.isDown();
			boolean valid = available() && minecraft.player.getData(LcAttachmentTypes.ITEM_OPERATIONS).sources().get(active.hand) == active.source;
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

	private static void refresh(LocalPlayer player) {
		if (sessionPlayer != player) {
			ACTIVE.clear();
			WAITING_FOR_IDENTITY.clear();
			sessionPlayer = player;
		}

		if (player == null) {
			return;
		}

		ItemOperations.refreshSources(player);
		if (!WAITING_FOR_IDENTITY.isEmpty()) {
			var sources = player.getData(LcAttachmentTypes.ITEM_OPERATIONS).sources();
			boolean usable = available();
			WAITING_FOR_IDENTITY.removeIf(edge -> {
				var active = edge.active;
				if (!usable || sources.get(active.hand) != active.source || player.tickCount - active.startedAt > ItemOperationState.SESSION_TIMEOUT_TICKS) {
					return true;
				}

				if (active.source.identity == null) {
					return false;
				}

				edge.dispatch(player);
				return true;
			});
		}
	}

	private static boolean available() {
		var minecraft = Minecraft.getInstance();
		return minecraft.player != null && minecraft.level != null && !minecraft.isPaused() && minecraft.isWindowActive()
				&& minecraft.screen == null && minecraft.player.isAlive() && !minecraft.player.isSpectator()
				&& !PlayerInteractionControl.keyboardBlocked() && !PlayerInteractionControl.mouseBlocked()
				&& !Stun.preventsActions(minecraft.player);
	}

	private static boolean press(ItemOperation operation) {
		if (!available()) {
			return false;
		}
		var player = Minecraft.getInstance().player;
		refresh(player);
		boolean consumed = false;
		for (var hand : InteractionHand.values()) {
			if (!ItemHands.canUse(player, hand)) {
				continue;
			}

			var stack = player.getItemInHand(hand);
			if (!(IItemOperations.source(stack.getItem()) instanceof IItemOperations item)) {
				continue;
			}
			var binding = item.operation(stack, operation, hand);
			if (binding == null) {
				continue;
			}
			consumed = true;
			int key = ItemOperationState.key(hand, operation);
			var source = player.getData(LcAttachmentTypes.ITEM_OPERATIONS).sources().get(hand);
			var previous = ACTIVE.get(key);
			if (source != null && (previous == null || previous.source != source)) {
				if (previous != null) {
					send(previous, ItemOperationPhase.CANCEL);
				}

				var active = new Active(hand, operation, source, nextSequence++, player.tickCount,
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
		var edge = new InputEdge(active, phase, player.isShiftKeyDown(), Minecraft.getInstance().options.keyUp.isDown(),
				player.getXRot(), player.getYRot());
		if (active.source.identity != null) {
			edge.dispatch(player);
		} else if (phase == ItemOperationPhase.CANCEL) {
			WAITING_FOR_IDENTITY.removeIf(pending -> pending.active == active);
		} else if (phase != ItemOperationPhase.KEEP_ALIVE && phase != ItemOperationPhase.REPEAT) {
			WAITING_FOR_IDENTITY.add(edge);
		}
	}

	private record InputEdge(Active active, ItemOperationPhase phase, boolean shift, boolean forward, float pitch, float yaw) {
		private void dispatch(LocalPlayer player) {
			var identity = active.source.identity;
			if (identity == null || phase != ItemOperationPhase.PRESS && !active.pressSent) {
				return;
			}

			var input = new ItemOperationPayload(active.hand, active.operation, phase, active.sequence,
					nextInput++, identity, active.source.slot, shift, forward, pitch, yaw);
			ItemOperations.enqueue(player, input);
			ClientPacketDistributor.sendToServer(input);
			active.pressSent = true;
		}
	}

	private static class Active {
		private final InteractionHand hand;
		private final ItemOperation operation;
		private final ItemOperationState.Source source;
		private final long sequence;
		private final long startedAt;
		private final ItemOperationBinding binding;
		private boolean longFired;
		private boolean pressSent;
		private long nextRepeat;
		private long lastSent;

		private Active(InteractionHand hand, ItemOperation operation, ItemOperationState.Source source, long sequence, long time,
		               ItemOperationBinding binding) {
			this.hand = hand;
			this.operation = operation;
			this.source = source;
			this.sequence = sequence;
			this.startedAt = time;
			this.binding = binding;
			this.nextRepeat = Math.max(1, binding.repeatTicks());
			lastSent = time;
		}
	}
}
