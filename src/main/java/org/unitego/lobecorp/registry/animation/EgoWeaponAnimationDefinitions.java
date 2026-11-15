package org.unitego.lobecorp.registry.animation;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerRig;
import org.unitego.lobecorp.animation.player.PlayerAnimationLayers;

import java.util.List;
import java.util.Set;

public class EgoWeaponAnimationDefinitions {
	private static final Identifier PLAYER_MODEL = LcPlayerRig.MODEL_ID;

	public static void init() {
		registerImported("solemn_lament", "single_fire_1", "double_fire_1");
		registerImported("love_and_hate", "staff_to_pistol");
		registerImported("magic_bullet", "aim_double", "fire", "fire_loop");
		LcAnimationDefinitions.register(Lobecorp.id("equipment/suspended_bell/head"), () ->
				LcAnimationDefinition.wrap(Lobecorp.id("equipment/suspended_bell"),
						Lobecorp.id("equipment/suspended_bell"), "idle").build());
		for (String motion : List.of("a1", "a2", "c1", "fold", "ground_cast", "throw", "recall", "charge",
				"brace", "reel", "dive", "land", "air_swing", "kick", "spin")) {
			var bones = switch (motion) {
				case "charge", "brace" -> Set.of("right_arm", "left_arm");
				case "c1", "dive", "land", "spin" -> Set.of("right_arm", "body");
				case "air_swing" -> Set.of("right_arm", "left_leg");
				case "kick" -> Set.of("right_arm", "right_leg");
				default -> Set.of("right_arm");
			};
			LcAnimationDefinitions.register(Lobecorp.id("equipment/suspended_bell/player/" + motion), () ->
					LcAnimationDefinition.wrap(PLAYER_MODEL,
									Lobecorp.id("entity/player/suspended_bell_player"), motion)
							.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withBones(bones)
									.withLayer(PlayerAnimationLayers.ACTION)
									.withChannels(Set.of(LcPlayerAnimationPolicy.Channel.ROTATION))
									.withFadeTicks(2, 4).withShortestRotationTransitions().withFirstPersonArms(true)).build());
		}
		for (int i = 0; i < 5; i++) {
			String clip = i == 0 ? "attack" : "attack" + i;
			int fadeIn = i == 0 ? 1 : 3;
			int fadeOut = i == 4 ? 20 : 10;
			LcAnimationDefinitions.register(Lobecorp.id("equipment/life_for_a_daredevil/" + i), () ->
					LcAnimationDefinition.wrap(PLAYER_MODEL,
									Lobecorp.id("entity/player/life_for_a_daredevil"), clip)
							.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withLayer(PlayerAnimationLayers.ACTION)
									.withFadeTicks(fadeIn, fadeOut)
									.withShortestRotationTransitions().withFirstPersonArms(true))
							.rootMotion(LcRootMotion.velocity("root",
									Set.of(LcRootMotion.Axis.X, LcRootMotion.Axis.Z), true))
							.onStop(LcRootMotion::stopVelocity).build());
		}
		LcAnimationDefinitions.register(Lobecorp.id("equipment/life_for_a_daredevil/special"), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL,
								Lobecorp.id("entity/player/life_for_a_daredevil"), "special_attack")
						.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withLayer(PlayerAnimationLayers.ACTION)
								.withFadeTicks(3, 5)
								.withShortestRotationTransitions().withFirstPersonArms(true))
						.rootMotion(LcRootMotion.velocity("root",
								Set.of(LcRootMotion.Axis.X, LcRootMotion.Axis.Z), true))
						.onStop(LcRootMotion::stopVelocity).build());
	}

	private static void registerImported(String weapon, String... clips) {
		var animation = Lobecorp.id("entity/player/" + weapon);
		for (String clip : clips) {
			LcAnimationDefinitions.register(Lobecorp.id("equipment/" + weapon + "/" + clip), () ->
					LcAnimationDefinition.wrap(PLAYER_MODEL, animation, clip)
							.playerAnimation(LcPlayerAnimationPolicy.fullOverride()
									.withBones(weapon.equals("love_and_hate") || !clip.equals("single_fire_1")
											? Set.of("body", "right_arm", "left_arm", "right_item", "left_item")
											: Set.of("body", "right_arm", "right_item"))
									.withLayer(PlayerAnimationLayers.ACTION)
									.withFadeTicks(2, 4).withShortestRotationTransitions().withFirstPersonArms(true)).build());
		}
	}
}

