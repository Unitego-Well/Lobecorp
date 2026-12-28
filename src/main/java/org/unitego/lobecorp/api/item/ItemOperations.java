package org.unitego.lobecorp.api.item;

import com.geckolib.animatable.GeoItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.network.tc.ItemOperationResultPayload;
import org.unitego.lobecorp.network.tc.ItemOperationResultPayload.Result;
import org.unitego.lobecorp.network.ts.item.ItemOperationPayload;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.seedoflight.api.control.Stun;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.operation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public interface ItemOperations {
	static void enqueue(Player player, ItemOperationPayload input) {
		var state = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		if (state.pending.size() < 128 && input.inputId() > state.lastInput
				&& Float.isFinite(input.pitch()) && Float.isFinite(input.yaw())) {
			state.pending.add(input);
		}
	}

	static void receive(Player player, InteractionHand hand, ItemOperation operation,
	                    ItemOperationPhase phase, long sequence) {
		refreshSources(player);
		receiveFromCurrentSource(player, hand, operation, phase, sequence);
	}

	private static void receiveFromCurrentSource(Player player, InteractionHand hand, ItemOperation operation,
	                                             ItemOperationPhase phase, long sequence) {
		var state = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		int key = ItemOperationState.key(hand, operation);
		var source = state.sources().get(hand);
		if (source == null || !(IItemOperations.source(source.stack.getItem()) instanceof IItemOperations item)) {
			return;
		}
		var session = state.sessions().get(key);
		var binding = session == null ? item.operation(source.stack, operation, hand) : session.binding;
		if (binding == null) {
			return;
		}
		long now = player.level().getGameTime();
		if (phase == ItemOperationPhase.PRESS) {
			if (session != null) {
				if (session.sequence == sequence) {
					session.refreshedAt = now;
				}
				return;
			}
			if (sequence <= state.sequences().getOrDefault(key, 0L) || !player.isAlive() || player.isSpectator()
					|| Stun.preventsActions(player)) {
				return;
			}
			state.sequences().put(key, sequence);
			session = new ItemOperationState.Session(source, sequence, now, binding);
			session.defaultHold = binding.longPressTicks() == 0 && binding.repeatTicks() == 0
					&& item.repeatsOnHold(operation) && session.rules.entries().flatMap(entry -> entry.triggers().stream())
					.noneMatch(trigger -> trigger.operation() == operation
							&& (trigger.gesture() == ItemOperationPhase.LONG_PRESS || trigger.gesture() == ItemOperationPhase.REPEAT));
			state.sessions().put(key, session);
			if (binding.immediate()) {
				submit(player, hand, source, operation, phase, 0, binding);
			} else if (session.defaultHold) {
				session.shortFired = true;
				submit(player, hand, source, operation, ItemOperationPhase.SHORT_PRESS, 0, binding);
			}
		} else if (session != null && session.sequence == sequence && session.source == source) {
			session.refreshedAt = now;
			long held = now - session.startedAt;
			if (phase == ItemOperationPhase.KEEP_ALIVE) {
				return;
			}
			if (phase == ItemOperationPhase.LONG_PRESS) {
				if (!session.longFired && !session.shortFired && binding.longPressTicks() > 0) {
					session.longFired = true;
					submit(player, hand, source, operation, phase, held, binding);
				}
				return;
			}
			if (phase == ItemOperationPhase.SHORT_PRESS) {
				if (!session.longFired && !session.shortFired && !binding.immediate()) {
					session.shortFired = true;
					submit(player, hand, source, operation, phase, held, binding);
				}
				return;
			}
			if (phase == ItemOperationPhase.REPEAT) {
				if (binding.repeatTicks() > 0 && now >= session.nextRepeat) {
					session.nextRepeat = now + binding.repeatTicks();
					submit(player, hand, source, operation, phase, held, binding);
				}
				return;
			}
			state.sessions().remove(key);
			if (phase == ItemOperationPhase.CANCEL) {
				source.buffered = null;
			}
			if (phase == ItemOperationPhase.RELEASE && binding.bufferTicks() > 0 && item.buffersRelease()) {
				submit(player, hand, source, operation, phase, held, binding);
			} else {
				item.onOperation(player, hand, operation, phase, held);
			}
		}
	}

	static void tick(Player player) {
		refreshSources(player);
		var state = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		processPendingInputs(player, state);
		long now = player.level().getGameTime();
		tickSessions(player, state, now);
		tickBufferedOperations(player, state, now);
	}

	private static void processPendingInputs(Player player, ItemOperationState state) {
		int remaining = state.pending.size();
		while (remaining-- > 0) {
			var input = state.pending.removeFirst();
			if (input.inputId() <= state.lastInput) {
				continue;
			}
			state.lastInput = input.inputId();
			var source = state.sources().get(input.hand());
			if (source == null || source.slot != input.slot() || !Objects.equals(source.identity, input.source())) {
				ItemOperationResultPayload.send(player, input.inputId(), Result.INVALIDATED);
				continue;
			}
			ItemOperationResultPayload.send(player, input.inputId(), Result.RECEIVED);
			state.processingInput = input.inputId();
			state.shift = input.shift();
			state.forward = input.forward();
			state.pitch = input.pitch();
			state.yaw = input.yaw();
			var session = state.sessions().get(ItemOperationState.key(input.hand(), input.operation()));
			state.inputRules = session == null ? source.stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY)
					: session.rules;
			try {
				receiveFromCurrentSource(player, input.hand(), input.operation(), input.phase(), input.sequence());
			} finally {
				state.inputRules = null;
				state.processingInput = 0;
			}
		}
	}

	private static void tickSessions(Player player, ItemOperationState state, long now) {
		for (var entry : List.copyOf(state.sessions().entrySet())) {
			int key = entry.getKey();
			var hand = InteractionHand.values()[key / ItemOperation.values().length];
			var operation = ItemOperation.values()[key % ItemOperation.values().length];
			var session = entry.getValue();
			var item = (IItemOperations) IItemOperations.source(session.source.stack.getItem());
			var binding = session.binding;
			if (binding == null || !player.isAlive() || player.isSpectator()
					|| Stun.preventsActions(player)
					|| now - session.refreshedAt > ItemOperationState.SESSION_TIMEOUT_TICKS) {
				receive(player, hand, operation, ItemOperationPhase.CANCEL, session.sequence);
				continue;
			}

			if (!player.level().isClientSide() && session.defaultHold && now > session.startedAt && now >= session.nextRepeat
					&& session.source.buffered == null) {
				session.nextRepeat = now + 1;
				state.inputRules = session.rules;
				try {
					var phase = binding.immediate() ? ItemOperationPhase.PRESS : ItemOperationPhase.SHORT_PRESS;
					item.onOperation(player, hand, operation, phase, now - session.startedAt);
				} finally {
					state.inputRules = null;
					state.requestedEntry = null;
				}
			}
		}
	}

	private static void tickBufferedOperations(Player player, ItemOperationState state, long now) {
		for (var entry : List.copyOf(state.sources().entrySet())) {
			var source = entry.getValue();
			var buffered = source.buffered;
			if (buffered == null) {
				continue;
			}
			var current = source.stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
			boolean targetValid = buffered.target() != null
					&& current.find(buffered.target().id()).filter(buffered.target()::equals).isPresent();
			boolean runtimeValid = isBufferedRuntimeValid(player, buffered, targetValid, now);
			if (now >= buffered.expiresAt() || !targetValid || !runtimeValid) {
				source.buffered = null;
				ItemOperationResultPayload.send(player, buffered.inputId(), Result.INVALIDATED);
				continue;
			}

			state.processingInput = buffered.inputId();
			state.pinnedEntry = buffered.target();
			state.pinnedRuntimeId = buffered.runtimeId();
			state.forward = buffered.forward();
			state.yaw = buffered.yaw();
			float previousPitch = state.pitch;
			state.pitch = buffered.pitch();
			try {
				if (((IItemOperations) IItemOperations.source(source.stack.getItem())).onOperation(player, entry.getKey(),
						buffered.operation(), buffered.phase(), 0)) {
					source.buffered = null;
					ItemOperationResultPayload.send(player, buffered.inputId(), Result.ACCEPTED);
				}
			} finally {
				state.processingInput = 0;
				state.pinnedEntry = null;
				state.pinnedRuntimeId = 0;
				state.forward = false;
				state.pitch = previousPitch;
			}
		}
	}

	private static boolean isBufferedRuntimeValid(Player player, ItemOperationState.Buffered buffered,
	                                              boolean targetValid, long now) {
		return buffered.runtimeId() == 0 || EntitySkillUtil.getActiveSkills(player).stream()
				.anyMatch(runtime -> runtime.id() == buffered.runtimeId())
				|| buffered.phase() == ItemOperationPhase.RELEASE && targetValid
				&& EntitySkillUtil.activeRuntimeData(player).multiStageSequences.values().stream()
				.anyMatch(sequence -> {
					var previous = sequence.pendingRuntime();
					return previous != null && previous.id() == buffered.runtimeId() && sequence.expiresAt() > now
							&& !EntitySkillUtil.isCasting(player, previous.skill().logic());
				});
	}

	static void assignSourceIdentity(ItemStack stack) {
		if (!stack.isEmpty() && IItemOperations.source(stack.getItem()) instanceof IItemOperations && !stack.has(LcDataComponents.WEAPON_SOURCE_ID)) {
			stack.set(LcDataComponents.WEAPON_SOURCE_ID, UUID.randomUUID());
		}
	}

	static void refreshSources(Player player) {
		var state = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		for (var hand : InteractionHand.values()) {
			if (!ItemHands.canUse(player, hand)) {
				if (player.isUsingItem() && player.getUsedItemHand() == hand) {
					player.stopUsingItem();
				}
				invalidateSource(player, hand);
				continue;
			}

			var stack = player.getItemInHand(hand);
			if (!player.level().isClientSide()) {
				assignSourceIdentity(stack);
			}
			if (!stack.isEmpty() && player.level() instanceof ServerLevel level
					&& stack.getItem() instanceof GeoItem) {
				GeoItem.getOrAssignId(stack, level);
			}
			int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1;
			var previous = state.sources().get(hand);
			if (previous != null && previous.refresh(stack, slot)) {
				continue;
			}
			invalidateSource(player, hand);
			if (!stack.isEmpty() && IItemOperations.source(stack.getItem()) instanceof IItemOperations) {
				state.sources().put(hand, new ItemOperationState.Source(stack, slot));
			}
		}
	}

	static void invalidateSource(Player player, InteractionHand hand) {
		var state = player.getExistingDataOrNull(LcAttachmentTypes.ITEM_OPERATIONS);
		if (state == null) {
			return;
		}
		var previous = state.sources().remove(hand);
		if (previous == null) {
			return;
		}
		if (player.isUsingItem() && player.getUsedItemHand() == hand) {
			player.stopUsingItem();
		}
		for (var operation : ItemOperation.values()) {
			var session = state.sessions().remove(ItemOperationState.key(hand, operation));
			if (session != null && IItemOperations.source(previous.stack.getItem()) instanceof IItemOperations item) {
				item.onOperation(player, hand, operation, ItemOperationPhase.CANCEL,
						player.level().getGameTime() - session.startedAt);
			}
		}
		if (previous.buffered != null) {
			ItemOperationResultPayload.send(player, previous.buffered.inputId(), Result.INVALIDATED);
		}
		WeaponSkillUtil.cancelSource(player, hand);
	}

	static void replacingStack(Player player, InteractionHand hand, ItemStack next) {
		var state = player.getExistingDataOrNull(LcAttachmentTypes.ITEM_OPERATIONS);
		var source = state == null ? null : state.sources().get(hand);
		int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1;
		if (source != null && !source.refresh(next, slot)) {
			invalidateSource(player, hand);
		}
	}

	private static void submit(Player player, InteractionHand hand, ItemOperationState.Source source,
	                           ItemOperation operation, ItemOperationPhase phase, long held,
	                           ItemOperationBinding binding) {
		var state = player.getData(LcAttachmentTypes.ITEM_OPERATIONS);
		state.requestedEntry = null;
		state.requestedRuntimeId = 0;
		if (((IItemOperations) IItemOperations.source(source.stack.getItem())).onOperation(player, hand, operation, phase, held)) {
			ItemOperationResultPayload.send(player, state.processingInput, Result.ACCEPTED);
		} else if (binding.bufferTicks() > 0 && source.buffered == null && state.requestedEntry != null) {
			long runtimeId = state.requestedRuntimeId;
			if (runtimeId == 0) {
				var active = EntitySkillUtil.getActiveSkills(player).stream()
						.filter(runtime -> runtime.weaponSource() != null && runtime.weaponSource().hand() == hand).toList();
				if (active.size() > 1) {
					ItemOperationResultPayload.send(player, state.processingInput, Result.REJECTED);
					return;
				}

				runtimeId = active.isEmpty() ? 0 : active.getFirst().id();
			}

			source.buffered = new ItemOperationState.Buffered(operation, phase,
					player.level().getGameTime() + binding.bufferTicks(), state.processingInput, runtimeId,
					state.requestedEntry, state.forward, state.yaw, state.pitch);
			ItemOperationResultPayload.send(player, state.processingInput, Result.WAITING);
		} else {
			ItemOperationResultPayload.send(player, state.processingInput, Result.REJECTED);
		}
	}
}
