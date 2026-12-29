package org.unitego.lobecorp.api.virtue;

public enum VirtueRating {
	I, II, III, IV, V, EX;

	public int wireId() {
		return org.unitego.seedoflight.api.virtue.VirtueRating.valueOf(name()).wireId();
	}

	public static VirtueRating byWireId(int id) {
		return valueOf(org.unitego.seedoflight.api.virtue.VirtueRating.byWireId(id).name());
	}

	public static VirtueRating of(double points) {
		return valueOf(org.unitego.seedoflight.api.virtue.VirtueRating.of(points).name());
	}
}
