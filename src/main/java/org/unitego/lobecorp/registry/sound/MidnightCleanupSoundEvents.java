package org.unitego.lobecorp.registry.sound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;

public interface MidnightCleanupSoundEvents {
	DeferredRegister<SoundEvent> REGISTER = Lobecorp.register(BuiltInRegistries.SOUND_EVENT);
	DeferredHolder<SoundEvent, SoundEvent> START = register("encounter.midnight_cleanup.start", "Encounter / Midnight Cleanup / Start", "遭遇／深夜清扫／开始");
	DeferredHolder<SoundEvent, SoundEvent> LOOP = register("encounter.midnight_cleanup.loop", "Encounter / Midnight Cleanup / Loop", "遭遇／深夜清扫／持续");
	DeferredHolder<SoundEvent, SoundEvent> END = register("encounter.midnight_cleanup.end", "Encounter / Midnight Cleanup / End", "遭遇／深夜清扫／结束");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path, String enUs, String zhCn) {
		var holder = REGISTER.register(path, () -> SoundEvent.createVariableRangeEvent(Lobecorp.id(path)));
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.soundEventText(holder, text));
		return holder;
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
