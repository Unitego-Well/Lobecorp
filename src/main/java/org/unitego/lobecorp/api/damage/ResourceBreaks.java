package org.unitego.lobecorp.api.damage;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.LcRegistries;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.world.entity.damage.PanicType;
import org.unitego.lobecorp.world.entity.damage.ResourceBreakState;
import org.unitego.lobecorp.world.entity.damage.SoulType;

import java.util.Objects;

public class ResourceBreaks {
	public static void setPanicType(LivingEntity entity, Holder<PanicType> type) {
		var id = Objects.requireNonNull(LcRegistries.PANIC_TYPE.getKey(type.value()), "恐慌类型尚未注册");
		ResourceBreakUtil.setType(entity, id, true);
	}

	public static void setSoulType(LivingEntity entity, Holder<SoulType> type) {
		var id = Objects.requireNonNull(LcRegistries.SOUL_TYPE.getKey(type.value()), "灵魂类型尚未注册");
		ResourceBreakUtil.setType(entity, id, false);
	}

	public static ResourceBreakState snapshot(LivingEntity entity) {
		return ResourceBreakUtil.state(entity);
	}
}
