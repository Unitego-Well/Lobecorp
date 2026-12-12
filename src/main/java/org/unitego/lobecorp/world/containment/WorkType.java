package org.unitego.lobecorp.world.containment;

import org.unitego.lobecorp.api.virtue.VirtueType;

public enum WorkType {
	INSTINCT(VirtueType.FORTITUDE),
	INSIGHT(VirtueType.PRUDENCE),
	ATTACHMENT(VirtueType.TEMPERANCE),
	REPRESSION(VirtueType.JUSTICE);

	private final VirtueType virtue;

	WorkType(VirtueType virtue) {
		this.virtue = virtue;
	}

	public VirtueType virtue() {
		return virtue;
	}
}
