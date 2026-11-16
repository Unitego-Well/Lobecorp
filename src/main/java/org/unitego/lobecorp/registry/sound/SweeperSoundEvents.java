package org.unitego.lobecorp.registry.sound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;

public interface SweeperSoundEvents {
	DeferredRegister<SoundEvent> REGISTER = Lobecorp.register(BuiltInRegistries.SOUND_EVENT);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_MOVE = register("entity.sweeper.move", "Sweeper moves", "清道夫移动", 32);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_ATTACK = register("entity.sweeper.attack", "Sweeper attacks", "清道夫攻击", 48);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_CLEAR_START = register("entity.sweeper.clear_start", "Sweeper begins cleaning", "清道夫开始清扫", 32);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_CLEAR_LOOP = register("entity.sweeper.clear_loop", "Sweeper cleans", "清道夫清扫", 32);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_CLEAR_END = register("entity.sweeper.clear_end", "Sweeper finishes cleaning", "清道夫结束清扫", 48);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_JUMP = register("entity.sweeper.jump", "Sweeper jumps", "清道夫跃起", 48);
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_LAND = register("entity.sweeper.land", "Sweeper lands", "清道夫落地", 64);

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path, String enUs, String zhCn, float range) {
		var holder = REGISTER.register(path, () -> SoundEvent.createFixedRangeEvent(Lobecorp.id(path), range));
		LangHandler.creates(REGISTER, enUs, zhCn, (langSet, text) -> langSet.soundEventText(holder, text));
		return holder;
	}

	/// 加载声明以登记延迟持有者，不在注册阶段取得声音实例。
	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
