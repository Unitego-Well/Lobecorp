package org.unitego.lobecorp.registry.sound;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public interface VioletOrdealSoundEvents {
	DeferredHolder<SoundEvent, SoundEvent> FRUIT_WALK = register(
			"entity.violet.fruit_of_understanding.walk");
	DeferredHolder<SoundEvent, SoundEvent> FRUIT_SUICIDE = register(
			"entity.violet.fruit_of_understanding.suicide");
	DeferredHolder<SoundEvent, SoundEvent> FRUIT_DEATH = register(
			"entity.violet.fruit_of_understanding.dead");
	DeferredHolder<SoundEvent, SoundEvent> GRANT_IDLE = register(
			"entity.violet.grant_us_love.idle");
	DeferredHolder<SoundEvent, SoundEvent> GRANT_DEATH = register(
			"entity.violet.grant_us_love.death");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
		return DeferredHolder.create(Registries.SOUND_EVENT, Identifier.fromNamespaceAndPath("containment", path));
	}

	static void registerTranslations() {
		TranslationRegistry.register(FRUIT_WALK.getId().toLanguageKey("sound"), "Fruit of Understanding walks", "理解的果实行走");
		TranslationRegistry.register(FRUIT_SUICIDE.getId().toLanguageKey("sound"), "Fruit of Understanding detonates", "理解的果实自爆");
		TranslationRegistry.register(FRUIT_DEATH.getId().toLanguageKey("sound"), "Fruit of Understanding dies", "理解的果实死亡");
		TranslationRegistry.register(GRANT_IDLE.getId().toLanguageKey("sound"), "Grant Us Love hums", "请给我们爱低鸣");
		TranslationRegistry.register(GRANT_DEATH.getId().toLanguageKey("sound"), "Grant Us Love dies", "请给我们爱死亡");
	}
}
