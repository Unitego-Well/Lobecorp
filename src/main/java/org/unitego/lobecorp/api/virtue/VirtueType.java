package org.unitego.lobecorp.api.virtue;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;

public enum VirtueType {
	FORTITUDE(LcAttributes.FORTITUDE_POINTS),
	PRUDENCE(LcAttributes.PRUDENCE_POINTS),
	TEMPERANCE(LcAttributes.TEMPERANCE_POINTS),
	JUSTICE(LcAttributes.JUSTICE_POINTS);

	private final Holder<Attribute> attribute;

	VirtueType(Holder<Attribute> attribute) {
		this.attribute = attribute;
	}

	public Holder<Attribute> attribute() {
		return attribute;
	}
}
