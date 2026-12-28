package org.unitego.lobecorp.registry.sound;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public interface SweeperSoundEvents {
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_MOVE = register("entity.sweeper.move");
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_ATTACK = register("entity.sweeper.attack");
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_CLEAR_START = register("entity.sweeper.clear_start");
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_CLEAR_LOOP = register("entity.sweeper.clear_loop");
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_CLEAR_END = register("entity.sweeper.clear_end");
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_JUMP = register("entity.sweeper.jump");
	DeferredHolder<SoundEvent, SoundEvent> SWEEPER_LAND = register("entity.sweeper.land");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
		return DeferredHolder.create(Registries.SOUND_EVENT, Identifier.fromNamespaceAndPath("containment", path));
	}

	static void registerTranslations() {
		TranslationRegistry.register(SWEEPER_MOVE.getId().toLanguageKey("sound"), "Sweeper moves", "清道夫移动");
		TranslationRegistry.register(SWEEPER_ATTACK.getId().toLanguageKey("sound"), "Sweeper attacks", "清道夫攻击");
		TranslationRegistry.register(SWEEPER_CLEAR_START.getId().toLanguageKey("sound"), "Sweeper begins cleaning", "清道夫开始清扫");
		TranslationRegistry.register(SWEEPER_CLEAR_LOOP.getId().toLanguageKey("sound"), "Sweeper cleans", "清道夫清扫");
		TranslationRegistry.register(SWEEPER_CLEAR_END.getId().toLanguageKey("sound"), "Sweeper finishes cleaning", "清道夫结束清扫");
		TranslationRegistry.register(SWEEPER_JUMP.getId().toLanguageKey("sound"), "Sweeper jumps", "清道夫跃起");
		TranslationRegistry.register(SWEEPER_LAND.getId().toLanguageKey("sound"), "Sweeper lands", "清道夫落地");
	}
}
