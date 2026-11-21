package org.unitego.lobecorp.world.item.equipment.armor;

public enum ArmorVisuals {
	NONE(false, false),
	ICON(true, false),
	GEO(false, true),
	GEO_ICON(true, true);

	private final boolean icon;
	private final boolean geo;

	ArmorVisuals(boolean icon, boolean geo) {
		this.icon = icon;
		this.geo = geo;
	}

	public boolean icon() {
		return icon;
	}

	public boolean geo() {
		return geo;
	}
}
