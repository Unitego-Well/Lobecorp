package org.unitego.lobecorp.registry.sound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;

public interface EnkephalinSoundEvents {
	DeferredRegister<SoundEvent> REGISTER = Lobecorp.register(BuiltInRegistries.SOUND_EVENT);
	public static final DeferredHolder<SoundEvent, SoundEvent> OPEN = register("enkephalin.open", "Can opens", "罐体：打开");
	public static final DeferredHolder<SoundEvent, SoundEvent> DRINK = register("enkephalin.drink", "Drinking", "罐体：饮用");
	public static final DeferredHolder<SoundEvent, SoundEvent> DRINK_UP = register("enkephalin.drink_up", "Can emptied", "罐体：饮尽");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path, String enUs, String zhCn) {
		var holder = REGISTER.register(path, () -> SoundEvent.createVariableRangeEvent(Lobecorp.id(path)));
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.soundEventText(holder, text));
		return holder;
	}

	public static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
