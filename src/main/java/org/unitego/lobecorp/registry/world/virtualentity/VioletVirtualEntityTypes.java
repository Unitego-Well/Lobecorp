package org.unitego.lobecorp.registry.world.virtualentity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.animation.VioletOrdealAnimationDefinitions;
import org.unitego.lobecorp.world.entity.ordeal.violet.effect.FruitBullet;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

public interface VioletVirtualEntityTypes {
	DeferredRegister<VirtualEntityType<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.VIRTUAL_ENTITY_TYPE);
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<FruitBullet>> FRUIT_BULLET = register("fruit_bullet");

	@SuppressWarnings("SameParameterValue")
	private static DeferredHolder<VirtualEntityType<?>, VirtualEntityType<FruitBullet>> register(String name) {
		return REGISTER.register(name, () -> new VirtualEntityType<>(FruitBullet::new, 96));
	}

	static void init(IEventBus bus) {
		VioletOrdealAnimationDefinitions.init();
		REGISTER.register(bus);
	}
}
