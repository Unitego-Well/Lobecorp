package org.unitego.lobecorp.registry.animation;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationSources;
import org.unitego.lobecorp.animation.player.LcPlayerRig;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.registry.sound.EnkephalinSoundEvents;
import org.unitego.lobecorp.world.item.animation.CannedEnkephalinAnimation;

import java.util.Set;
import java.util.Map;
import java.util.function.Supplier;

public interface CannedEnkephalinAnimationDefinitions {
	public static final LcAnimationDefinitionRef RIGHT = register("item/canned_enkephalin", CannedEnkephalinAnimationDefinitions::createRight);
	public static final LcAnimationDefinitionRef LEFT = register("item/canned_enkephalin_left", CannedEnkephalinAnimationDefinitions::createLeft);
	Identifier MODEL = LcPlayerRig.MODEL_ID;
	Identifier RIGHT_ANIMATION = Lobecorp.id("entity/player/canned_enkephalin");
	Identifier LEFT_ANIMATION = Lobecorp.id("entity/player/canned_enkephalin_left");

	public static void init() {
	}

	private static LcAnimationDefinitionRef register(String path, Supplier<LcAnimationDefinition> definition) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), definition);
	}

	private static LcAnimationDefinition createRight() {
		return create(RIGHT_ANIMATION);
	}

	private static LcAnimationDefinition createLeft() {
		return create(LEFT_ANIMATION);
	}

	private static LcAnimationDefinition create(Identifier animation) {
		return LcAnimationDefinition.wrap(MODEL, animation, "canned_enkephalin")
				.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withBones(Set.of("head", "right_arm", "left_arm"))
						.withSources(Map.of(LcPlayerAnimationSources.VANILLA_LOOK, 1.0))
						.withFirstPersonArms(true))
				.onTick(CannedEnkephalinAnimation::tick).onStop(CannedEnkephalinAnimation::finish)
				.at(0.625, instance -> sound(instance, EnkephalinSoundEvents.OPEN.get()))
				.at(1.7083, instance -> sound(instance, EnkephalinSoundEvents.DRINK.get()))
				.at(1.9583, instance -> sound(instance, EnkephalinSoundEvents.DRINK.get()))
				.at(2.2083, instance -> sound(instance, EnkephalinSoundEvents.DRINK.get()))
				.at(2.5417, instance -> sound(instance, EnkephalinSoundEvents.DRINK_UP.get()))
				.at(3.2917, instance -> sound(instance, SoundEvents.PLAYER_BURP)).build();
	}

	private static void sound(LcAnimationInstance instance, SoundEvent sound) {
		var entity = instance.sourceEntity();
		if (entity != null) {
			instance.level().playSound(null, entity.blockPosition(), sound, SoundSource.PLAYERS, 1, 1);
		}
	}
}
