package org.unitego.lobecorp.registry.world.entity;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.damage.SoulType;

public interface SoulTypes {
	DeferredRegister<SoulType> REGISTER = DeferredRegister.create(LcRegistrieKeys.SOUL_TYPE, Lobecorp.NAMESPACE);
	DeferredHolder<SoulType, SoulType> FINAL_CURTAIN = register("final_curtain", new SoulType(0.1, -1, 0.10));
	DeferredHolder<SoulType, SoulType> FRACTURED_ECHO = register("fractured_echo", new SoulType(0.5, 0, 0.05));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<SoulType, SoulType> register(String name, SoulType type) {
		return REGISTER.register(name, () -> type);
	}
}
