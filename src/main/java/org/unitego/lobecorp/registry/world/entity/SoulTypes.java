package org.unitego.lobecorp.registry.world.entity;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.damage.SoulType;

public interface SoulTypes {
	DeferredRegister<SoulType> REGISTER = DeferredRegister.create(LcRegistrieKeys.SOUL_TYPE, Lobecorp.NAMESPACE);
	DeferredHolder<SoulType, SoulType> FINAL_CURTAIN = register("final_curtain", 0.1, -1);
	DeferredHolder<SoulType, SoulType> FRACTURED_ECHO = register("fractured_echo", 0.5, 0);

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<SoulType, SoulType> register(String name, double multiplier, int duration) {
		return REGISTER.register(name, () -> new SoulType(multiplier, duration));
	}
}
