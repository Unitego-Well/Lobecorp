package org.unitego.lobecorp.api.damage;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.world.entity.damage.PanicType;
import org.unitego.lobecorp.world.entity.damage.ResourceBreakState;
import org.unitego.lobecorp.world.entity.damage.SoulType;

public class ResourceBreaks {
	public static void setPanicType(LivingEntity entity, Holder<PanicType> type) {
		ResourceBreakUtil.setPanicType(entity, type);
	}

	public static void setSoulType(LivingEntity entity, Holder<SoulType> type) {
		ResourceBreakUtil.setSoulType(entity, type);
	}

	public static ResourceBreakState snapshot(LivingEntity entity) {
		return ResourceBreakUtil.state(entity);
	}
}
