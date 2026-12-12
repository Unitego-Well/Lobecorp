package org.unitego.lobecorp.registry.world.entity;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.damage.CombatPanicType;
import org.unitego.lobecorp.world.entity.damage.PanicType;

public interface PanicTypes {
	DeferredRegister<PanicType> REGISTER = DeferredRegister.create(LcRegistrieKeys.PANIC_TYPE, Lobecorp.NAMESPACE);
	DeferredHolder<PanicType, CombatPanicType> PANIC = register("panic", CombatPanicType.Behavior.PANIC);
	DeferredHolder<PanicType, CombatPanicType> ATROPHIED = register("atrophied", CombatPanicType.Behavior.ATROPHIED);
	DeferredHolder<PanicType, CombatPanicType> AGITATED = register("agitated", CombatPanicType.Behavior.AGITATED);

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<PanicType, CombatPanicType> register(String name, CombatPanicType.Behavior behavior) {
		return REGISTER.register(name, () -> new CombatPanicType(behavior));
	}
}
