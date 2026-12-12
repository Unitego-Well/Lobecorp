package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ContinuousDamageState {
	public static final Codec<ContinuousDamageState> CODEC = Codec.unboundedMap(Identifier.CODEC, DamageTypeStack.CODEC)
			.xmap(ContinuousDamageState::new, ContinuousDamageState::snapshot);
	private final Map<Identifier, DamageTypeStack> effects;
	private @Nullable Vec3 lastPosition;
	private float lastYaw;
	private float lastPitch;
	private int lastSelectedSlot = -1;
	private ItemStack lastMainItem = ItemStack.EMPTY;
	private int syncedAtAge;

	public ContinuousDamageState() {
		this(Map.of());
	}

	public ContinuousDamageState(Map<Identifier, DamageTypeStack> effects) {
		this.effects = new LinkedHashMap<>(effects);
	}

	public Map<Identifier, DamageTypeStack> snapshot() {
		return Collections.unmodifiableMap(new LinkedHashMap<>(effects));
	}

	public @Nullable DamageTypeStack get(Identifier key) {
		return effects.get(key);
	}

	public void put(Identifier key, DamageTypeStack stack) {
		effects.put(key, stack);
	}

	public void remove(Identifier key) {
		effects.remove(key);
	}

	public boolean isEmpty() {
		return effects.isEmpty();
	}

	public void clear() {
		effects.clear();
	}

	public @Nullable Vec3 lastPosition() {
		return lastPosition;
	}

	public float lastYaw() {
		return lastYaw;
	}

	public float lastPitch() {
		return lastPitch;
	}

	public int lastSelectedSlot() {
		return lastSelectedSlot;
	}

	public boolean selectedItemChanged(int slot, ItemStack item) {
		return lastSelectedSlot != slot || !ItemStack.isSameItemSameComponents(lastMainItem, item);
	}

	public void sampleMotion(Vec3 position, float yaw, float pitch, int slot, ItemStack item) {
		lastPosition = position;
		lastYaw = yaw;
		lastPitch = pitch;
		lastSelectedSlot = slot;
		if (!ItemStack.isSameItemSameComponents(lastMainItem, item)) {
			lastMainItem = item.copy();
		}
	}

	public void syncedAtAge(int age) {
		syncedAtAge = age;
	}

	public int syncedAtAge() {
		return syncedAtAge;
	}
}
