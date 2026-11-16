package org.unitego.lobecorp.registry.sound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;

public interface EgoEquipmentSoundEvents {
	DeferredRegister<SoundEvent> REGISTER = Lobecorp.register(BuiltInRegistries.SOUND_EVENT);
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_BLACK = register("item.solemn_lament_weapon.attack.black", "Solemn Lament fires", "圣宣·黑开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_WHITE = register("item.solemn_lament_weapon.attack.white", "Solemn Lament fires", "圣宣·白开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_BLACK_STRONG = register("item.solemn_lament_weapon.stongattack.black", "Solemn Lament charged shot", "圣宣·黑蓄力开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_WHITE_STRONG = register("item.solemn_lament_weapon.stongattack.white", "Solemn Lament charged shot", "圣宣·白蓄力开火");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path, String enUs, String zhCn) {
		var holder = REGISTER.register(path, () -> SoundEvent.createVariableRangeEvent(Lobecorp.id(path)));
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.soundEventText(holder, text));
		return holder;
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
