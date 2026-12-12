package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import top.theillusivec4.curios.api.SlotContext;

import java.util.HashMap;
import java.util.Map;

public final class PeriodicHealingComponent implements ICurioComponent {
	private static final int INTERVAL_TICKS = 100;

	@Override
	public void tick(SlotContext context, ItemStack stack) {
		if (context.cosmetic()) {
			return;
		}

		var wearer = context.entity();
		if (!wearer.isAlive() || wearer.getHealth() >= wearer.getMaxHealth()) {
			unequip(context, stack);
			return;
		}

		var state = wearer.getData(LcAttachmentTypes.CURIO_HEALING);
		var timers = state.slots.computeIfAbsent(context.identifier(), slot -> new HashMap<>());
		var timer = timers.get(context.index());
		if (timer == null || timer.stack != stack) {
			timer = new Timer(stack);
			timers.put(context.index(), timer);
		}

		if (++timer.elapsed >= INTERVAL_TICKS) {
			timer.elapsed = 0;
			wearer.heal(1.0F);
		}
	}

	@Override
	public void unequip(SlotContext context, ItemStack stack) {
		if (context.cosmetic()) {
			return;
		}

		var wearer = context.entity();
		var state = wearer.getExistingDataOrNull(LcAttachmentTypes.CURIO_HEALING);
		if (state == null) {
			return;
		}

		var timers = state.slots.get(context.identifier());
		if (timers == null) {
			return;
		}

		timers.remove(context.index());
		if (timers.isEmpty()) {
			state.slots.remove(context.identifier());
		}
		if (state.slots.isEmpty()) {
			wearer.removeData(LcAttachmentTypes.CURIO_HEALING);
		}
	}

	public static final class State {
		private final Map<String, Map<Integer, Timer>> slots = new HashMap<>();
	}

	private static final class Timer {
		private final ItemStack stack;
		private int elapsed;

		private Timer(ItemStack stack) {
			this.stack = stack;
		}
	}
}
