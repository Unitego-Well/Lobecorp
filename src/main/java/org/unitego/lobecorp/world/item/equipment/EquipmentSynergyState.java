package org.unitego.lobecorp.world.item.equipment;

import com.google.common.collect.ImmutableMultimap;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Set;

public class EquipmentSynergyState {
	private boolean dirty = true;
	private boolean armorSuitActive;
	private ImmutableMultimap<Holder<Attribute>, AttributeModifier> armorSuitModifiers = ImmutableMultimap.of();
	private Set<String> gifts = Set.of();

	public boolean dirty() {
		return dirty;
	}

	public void markDirty() {
		dirty = true;
	}

	public void updateArmorSuit(boolean active) {
		if (armorSuitActive != active) {
			armorSuitActive = active;
			markDirty();
		}
	}

	public ImmutableMultimap<Holder<Attribute>, AttributeModifier> armorSuitModifiers() {
		return armorSuitModifiers;
	}

	public void setArmorSuitModifiers(ImmutableMultimap<Holder<Attribute>, AttributeModifier> modifiers) {
		armorSuitModifiers = modifiers;
	}

	public void refreshed(Set<String> gifts) {
		this.gifts = Set.copyOf(gifts);
		dirty = false;
	}

	public boolean hasGift(String gift) {
		return gifts.contains(gift);
	}
}
