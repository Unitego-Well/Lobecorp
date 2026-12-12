package org.unitego.lobecorp.registry.sound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;

public interface VioletOrdealSoundEvents {
	DeferredRegister<SoundEvent> REGISTER = Lobecorp.register(BuiltInRegistries.SOUND_EVENT);
	DeferredHolder<SoundEvent, SoundEvent> FRUIT_WALK = register(
			"entity.violet.fruit_of_understanding.walk", "Fruit of Understanding walks", "理解的果实行走");
	DeferredHolder<SoundEvent, SoundEvent> FRUIT_SUICIDE = register(
			"entity.violet.fruit_of_understanding.suicide", "Fruit of Understanding detonates", "理解的果实自爆");
	DeferredHolder<SoundEvent, SoundEvent> FRUIT_DEATH = register(
			"entity.violet.fruit_of_understanding.dead", "Fruit of Understanding dies", "理解的果实死亡");
	DeferredHolder<SoundEvent, SoundEvent> GRANT_IDLE = register(
			"entity.violet.grant_us_love.idle", "Grant Us Love hums", "请给我们爱低鸣");
	DeferredHolder<SoundEvent, SoundEvent> GRANT_DEATH = register(
			"entity.violet.grant_us_love.death", "Grant Us Love dies", "请给我们爱死亡");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String name, String enUs, String zhCn) {
		var holder = REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(Lobecorp.id(name)));
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.soundEventText(holder, text));
		return holder;
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
