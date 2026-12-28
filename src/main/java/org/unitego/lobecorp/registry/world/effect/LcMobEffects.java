package org.unitego.lobecorp.registry.world.effect;

import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.unitego.abnormalities.QueenMobEffects;
import org.unitego.seedoflight.api.control.Stun;


public interface LcMobEffects {
	DeferredHolder<MobEffect, MobEffect> STUN = Stun.EFFECT;
	DeferredHolder<MobEffect, MobEffect> HATRED_MARK = QueenMobEffects.HATRED_MARK;
	DeferredHolder<MobEffect, MobEffect> QUEEN_DAMAGE_REDUCTION = QueenMobEffects.QUEEN_DAMAGE_REDUCTION;
}
