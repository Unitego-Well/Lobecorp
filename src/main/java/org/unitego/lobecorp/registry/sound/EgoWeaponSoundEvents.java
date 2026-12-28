package org.unitego.lobecorp.registry.sound;

import org.unitego.lobecorp.registry.translation.TranslationRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public interface EgoWeaponSoundEvents {
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_BLACK = register("item.solemn_lament_weapon.attack.black", "Solemn Lament fires", "圣宣·黑开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_WHITE = register("item.solemn_lament_weapon.attack.white", "Solemn Lament fires", "圣宣·白开火");

	private static DeferredHolder<SoundEvent, SoundEvent> register(String path, String enUs, String zhCn) {
		var id = Identifier.fromNamespaceAndPath("ego_equipment", path);
		TranslationRegistry.register(id.toLanguageKey("sound"), enUs, zhCn);
		return DeferredHolder.create(Registries.SOUND_EVENT, id);
	}
}
