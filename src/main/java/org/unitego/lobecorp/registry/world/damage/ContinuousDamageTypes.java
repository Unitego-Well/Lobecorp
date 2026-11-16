package org.unitego.lobecorp.registry.world.damage;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.damage.continuous.ActionTriggeredDamageType;
import org.unitego.lobecorp.world.entity.damage.continuous.ContinuousDamageType;
import org.unitego.lobecorp.world.entity.damage.continuous.PeriodicDamageType;

import java.util.function.Supplier;

public interface ContinuousDamageTypes {
	DeferredRegister<ContinuousDamageType> REGISTER = DeferredRegister.create(LcRegistrieKeys.CONTINUOUS_DAMAGE_TYPE, Lobecorp.NAMESPACE);
	/// 内置模板只定义行为，伤害默认0，调用方显式给出实际伤害参数。
	DeferredHolder<ContinuousDamageType, PeriodicDamageType> PERIODIC = register("periodic", () -> new PeriodicDamageType(0, 20));
	DeferredHolder<ContinuousDamageType, ActionTriggeredDamageType> ACTION_TRIGGERED = register("action_triggered", () -> new ActionTriggeredDamageType(0, 20));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static <T extends ContinuousDamageType> DeferredHolder<ContinuousDamageType, T> register(String name, Supplier<T> factory) {
		return REGISTER.register(name, factory);
	}
}
