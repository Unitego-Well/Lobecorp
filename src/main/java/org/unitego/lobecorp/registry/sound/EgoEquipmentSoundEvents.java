package org.unitego.lobecorp.registry.sound;

import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public interface EgoEquipmentSoundEvents {
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_BLACK = LcSoundEvents.register("item.solemn_lament_weapon.attack.black", "Solemn Lament fires", "圣宣·黑开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_WHITE = LcSoundEvents.register("item.solemn_lament_weapon.attack.white", "Solemn Lament fires", "圣宣·白开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_BLACK_STRONG = LcSoundEvents.register("item.solemn_lament_weapon.stongattack.black", "Solemn Lament charged shot", "圣宣·黑蓄力开火");
	DeferredHolder<SoundEvent, SoundEvent> SOLEMN_WHITE_STRONG = LcSoundEvents.register("item.solemn_lament_weapon.stongattack.white", "Solemn Lament charged shot", "圣宣·白蓄力开火");

	static void init() {
	}
}
