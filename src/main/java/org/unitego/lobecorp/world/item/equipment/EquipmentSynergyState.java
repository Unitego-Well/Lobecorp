package org.unitego.lobecorp.world.item.equipment;

import java.util.Set;

public class EquipmentSynergyState {
	private boolean dirty = true;
	private Set<String> gifts = Set.of();

	public boolean dirty() {
		return dirty;
	}

	public void markDirty() {
		dirty = true;
	}

	public void refreshed(Set<String> gifts) {
		this.gifts = Set.copyOf(gifts);
		dirty = false;
	}

	public boolean hasGift(String gift) {
		return gifts.contains(gift);
	}
}
