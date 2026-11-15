package org.unitego.lobecorp.registry.world.damage;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageActionType;

public interface DamageActions {
	DeferredRegister<DamageActionType> REGISTER = DeferredRegister.create(LcRegistrieKeys.DAMAGE_ACTION_TYPE, Lobecorp.NAMESPACE);
	Identifier GUI_OPEN = register("gui_open", true, false);
	Identifier GUI_CLOSE = register("gui_close", true, false);
	Identifier CONTAINER_OPEN = register("container_open", true, false);
	Identifier CONTAINER_CLOSE = register("container_close", true, false);
	Identifier ITEM_SWITCH = register("item_switch", false, false);
	Identifier ITEM_DROP = register("item_drop", false, false);
	Identifier ITEM_USE = register("item_use", false, false);
	Identifier ITEM = register("item", false, false);
	Identifier ATTACK = register("attack", true, false);
	Identifier DIG = register("dig", true, false);
	Identifier TURN = register("turn", false, false);
	Identifier MOVE = register("move", false, false);
	Identifier JUMP = register("jump", false, false);
	Identifier KEY_PRESS = register("key_press", true, false);
	Identifier TEXT_INPUT = register("text_input", true, false);
	Identifier TEXT_SUBMIT = register("text_submit", true, false);
	Identifier TEXT_CHARACTER = register("text_character", true, true);
	Identifier HURT = register("hurt", false, false);
	Identifier PERIODIC = register("periodic", false, false);

	private static Identifier register(String name, boolean client, boolean characters) {
		REGISTER.register(name, () -> new DamageActionType(client, characters));
		return Lobecorp.id(name);
	}
}
