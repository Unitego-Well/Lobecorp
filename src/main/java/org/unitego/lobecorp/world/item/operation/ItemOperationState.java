package org.unitego.lobecorp.world.item.operation;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.network.ts.item.ItemOperationPayload;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.component.ItemSkills;

import java.util.*;

public class ItemOperationState {
	public static final int SESSION_TIMEOUT_TICKS = 40;
	private final Map<InteractionHand, Source> sources = new EnumMap<>(InteractionHand.class);
	private final Map<Integer, Session> sessions = new HashMap<>();
	private final Map<Integer, Long> sequences = new HashMap<>();
	protected boolean nativeAttack;
	public long processingInput;
	public boolean shift;
	public boolean forward;
	public float pitch;
	public float yaw;
	public final ArrayDeque<ItemOperationPayload> pending = new ArrayDeque<>();
	public long lastInput;
	public @Nullable ItemSkillEntry requestedEntry;
	public long requestedRuntimeId;
	public @Nullable ItemSkillEntry pinnedEntry;
	public long pinnedRuntimeId;
	public @Nullable ItemSkills inputRules;

	public Map<Integer, Long> sequences() {
		return sequences;
	}

	public Map<InteractionHand, Source> sources() {
		return sources;
	}

	public Map<Integer, Session> sessions() {
		return sessions;
	}

	public static int key(InteractionHand hand, ItemOperation operation) {
		return hand.ordinal() * ItemOperation.values().length + operation.ordinal();
	}

	public static class Source {
		public ItemStack stack;
		public @Nullable UUID identity;
		public final int slot;
		public @Nullable Buffered buffered;

		public Source(ItemStack stack, int slot) {
			this.stack = stack;
			this.slot = slot;
			this.identity = stack.get(LcDataComponents.WEAPON_SOURCE_ID);
		}

		public boolean refresh(ItemStack current, int currentSlot) {
			if (currentSlot != slot || current.isEmpty() || current.getItem() != stack.getItem()) {
				return false;
			}

			var currentIdentity = current.get(LcDataComponents.WEAPON_SOURCE_ID);
			var expected = identity != null ? identity : stack.get(LcDataComponents.WEAPON_SOURCE_ID);
			if (expected == null ? current != stack : !expected.equals(currentIdentity)) {
				return false;
			}

			identity = currentIdentity;
			stack = current;
			return true;
		}
	}

	public record Buffered(ItemOperation operation, ItemOperationPhase phase, long expiresAt,
	                       long inputId, long runtimeId,
	                       @Nullable ItemSkillEntry target, boolean forward, float yaw, float pitch) {
	}

	public static class Session {
		public final Source source;
		public final long sequence;
		public final long startedAt;
		public final ItemOperationBinding binding;
		public final ItemSkills rules;
		public long refreshedAt;
		public boolean longFired;
		public boolean shortFired;
		public boolean defaultHold;
		private boolean defenseConsumed;

		public boolean consumeDefensePress() {
			if (defenseConsumed) {
				return false;
			}
			defenseConsumed = true;
			return true;
		}
		public long nextRepeat;

		public Session(Source source, long sequence, long time, ItemOperationBinding binding) {
			this.source = source;
			this.sequence = sequence;
			this.startedAt = time;
			this.binding = binding;
			this.rules = source.stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
			this.refreshedAt = time;
			this.nextRepeat = time;
		}
	}
}
