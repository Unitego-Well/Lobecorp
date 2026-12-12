package org.unitego.lobecorp.registry.world.damage;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageActionType;

public interface DamageActions {
	DeferredRegister<DamageActionType> REGISTER = DeferredRegister.create(LcRegistrieKeys.DAMAGE_ACTION_TYPE, Lobecorp.NAMESPACE);
	DeferredHolder<DamageActionType, DamageActionType> GUI_OPEN = register("gui_open", true, false);
	DeferredHolder<DamageActionType, DamageActionType> GUI_CLOSE = register("gui_close", true, false);
	DeferredHolder<DamageActionType, DamageActionType> CONTAINER_OPEN = register("container_open", true, false);
	DeferredHolder<DamageActionType, DamageActionType> CONTAINER_CLOSE = register("container_close", true, false);
	DeferredHolder<DamageActionType, DamageActionType> ITEM_SWITCH = register("item_switch", false, false);
	DeferredHolder<DamageActionType, DamageActionType> ITEM_DROP = register("item_drop", false, false);
	DeferredHolder<DamageActionType, DamageActionType> ITEM_USE = register("item_use", false, false);
	DeferredHolder<DamageActionType, DamageActionType> ITEM = register("item", false, false);
	DeferredHolder<DamageActionType, DamageActionType> ATTACK = register("attack", true, false);
	DeferredHolder<DamageActionType, DamageActionType> DIG = register("dig", true, false);
	DeferredHolder<DamageActionType, DamageActionType> TURN = register("turn", false, false);
	DeferredHolder<DamageActionType, DamageActionType> MOVE = register("move", false, false);
	DeferredHolder<DamageActionType, DamageActionType> JUMP = register("jump", false, false);
	DeferredHolder<DamageActionType, DamageActionType> KEY_PRESS = register("key_press", true, false);
	DeferredHolder<DamageActionType, DamageActionType> TEXT_INPUT = register("text_input", true, false);
	DeferredHolder<DamageActionType, DamageActionType> TEXT_SUBMIT = register("text_submit", true, false);
	DeferredHolder<DamageActionType, DamageActionType> TEXT_CHARACTER = register("text_character", true, true);
	DeferredHolder<DamageActionType, DamageActionType> HURT = register("hurt", false, false);
	DeferredHolder<DamageActionType, DamageActionType> PERIODIC = register("periodic", false, false);

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<DamageActionType, DamageActionType> register(String name, boolean client, boolean characters) {
		return REGISTER.register(name, () -> new DamageActionType(client, characters));
	}
}
