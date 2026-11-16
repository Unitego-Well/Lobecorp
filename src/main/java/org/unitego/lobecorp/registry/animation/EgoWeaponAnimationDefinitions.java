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

public interface EgoWeaponAnimationDefinitions {
	Identifier PLAYER_MODEL = LcPlayerRig.MODEL_ID;
	String SUSPENDED_BELL = "suspended_bell";
	String LIFE_FOR_A_DAREDEVIL = "life_for_a_daredevil";
	String ENTITY_PLAYER_PREFIX = "entity/player/";
	String EQUIPMENT_PREFIX = "equipment/";

	LcAnimationDefinitionRef SUSPENDED_BELL_HEAD = LcAnimationDefinitions.register(Lobecorp.id(EQUIPMENT_PREFIX + SUSPENDED_BELL + "/head"), () ->
			LcAnimationDefinition.wrap(Lobecorp.id(EQUIPMENT_PREFIX + SUSPENDED_BELL),
					Lobecorp.id(EQUIPMENT_PREFIX + SUSPENDED_BELL), "idle").build());
	LcAnimationDefinitionRef SOLEMN_LAMENT_SINGLE_FIRE = registerImported("equipment/solemn_lament/single_fire_1", Lobecorp.id("entity/player/solemn_lament"), "single_fire_1",
			Set.of("body", "right_arm", "right_item"));
	LcAnimationDefinitionRef SOLEMN_LAMENT_DOUBLE_FIRE = registerImported("equipment/solemn_lament/double_fire_1", Lobecorp.id("entity/player/solemn_lament"), "double_fire_1",
			Set.of("body", "right_arm", "left_arm", "right_item", "left_item"));
	LcAnimationDefinitionRef SOLEMN_LAMENT_SINGLE_IDLE = registerSolemnHeld("single_idle");
	LcAnimationDefinitionRef SOLEMN_LAMENT_SINGLE_RUN = registerSolemnHeld("single_run");
	LcAnimationDefinitionRef SOLEMN_LAMENT_SINGLE_IDLE_MIRRORED = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/solemn_lament/single_idle_mirrored"), SOLEMN_LAMENT_SINGLE_IDLE, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef SOLEMN_LAMENT_SINGLE_RUN_MIRRORED = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/solemn_lament/single_run_mirrored"), SOLEMN_LAMENT_SINGLE_RUN, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef SOLEMN_LAMENT_DOUBLE_IDLE = registerSolemnHeld("double_idle");
	LcAnimationDefinitionRef SOLEMN_LAMENT_DOUBLE_RUN = registerSolemnHeld("double_run");
	LcAnimationDefinitionRef LOVE_AND_HATE_STAFF_TO_PISTOL = registerImported("equipment/love_and_hate/staff_to_pistol", Lobecorp.id("entity/player/love_and_hate"), "staff_to_pistol",
			Set.of("body", "right_arm", "left_arm", "right_item", "left_item"));
	LcAnimationDefinitionRef LOVE_AND_HATE_IDLE = registerHeld("equipment/love_and_hate/staff_idle",
			Lobecorp.id("entity/player/love_and_hate"), "staff_idle");
	LcAnimationDefinitionRef LOVE_AND_HATE_WALK = registerHeld("equipment/love_and_hate/staff_walk",
			Lobecorp.id("entity/player/love_and_hate"), "staff_walk");
	LcAnimationDefinitionRef LOVE_AND_HATE_IDLE_MIRRORED = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/love_and_hate/staff_idle_mirrored"), LOVE_AND_HATE_IDLE, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef LOVE_AND_HATE_WALK_MIRRORED = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/love_and_hate/staff_walk_mirrored"), LOVE_AND_HATE_WALK, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE = registerImported("equipment/magic_bullet/fire", Lobecorp.id("entity/player/magic_bullet"), "fire",
			Set.of("body", "right_arm", "left_arm", "right_item", "left_item"));
	LcAnimationDefinitionRef MAGIC_BULLET_AIM = registerImported("equipment/magic_bullet/aim_double", Lobecorp.id("entity/player/magic_bullet"), "aim_double",
			Set.of("body", "right_arm", "left_arm", "right_item", "left_item"));
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_LOOP = registerImported("equipment/magic_bullet/fire_loop", Lobecorp.id("entity/player/magic_bullet"), "fire_loop",
			Set.of("body", "right_arm", "left_arm", "right_item", "left_item"));
	LcAnimationDefinitionRef MAGIC_BULLET_IDLE = registerHeld("equipment/magic_bullet/idle",
			Lobecorp.id("entity/player/magic_bullet"), "idle");
	LcAnimationDefinitionRef MAGIC_BULLET_RUN = registerHeld("equipment/magic_bullet/run",
			Lobecorp.id("entity/player/magic_bullet"), "run");
	LcAnimationDefinitionRef MAGIC_BULLET_IDLE_MIRRORED = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/magic_bullet/idle_mirrored"), MAGIC_BULLET_IDLE, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef MAGIC_BULLET_RUN_MIRRORED = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/magic_bullet/run_mirrored"), MAGIC_BULLET_RUN, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef LIFE_FOR_A_DAREDEVIL_SPECIAL = registerLifeAnimation("special", "special_attack", 3, 5);

	LcAnimationDefinitionRef LIFE_FOR_A_DAREDEVIL_ATTACK_0 = registerLifeAnimation("0", "attack", 1, 10);
	LcAnimationDefinitionRef LIFE_FOR_A_DAREDEVIL_ATTACK_1 = registerLifeAnimation("1", "attack1", 3, 10);
	LcAnimationDefinitionRef LIFE_FOR_A_DAREDEVIL_ATTACK_2 = registerLifeAnimation("2", "attack2", 3, 10);
	LcAnimationDefinitionRef LIFE_FOR_A_DAREDEVIL_ATTACK_3 = registerLifeAnimation("3", "attack3", 3, 10);
	LcAnimationDefinitionRef LIFE_FOR_A_DAREDEVIL_ATTACK_4 = registerLifeAnimation("4", "attack4", 3, 20);

	List<LcAnimationDefinitionRef> LIFE_FOR_A_DAREDEVIL_ATTACKS = List.of(
			LIFE_FOR_A_DAREDEVIL_ATTACK_0, LIFE_FOR_A_DAREDEVIL_ATTACK_1, LIFE_FOR_A_DAREDEVIL_ATTACK_2,
			LIFE_FOR_A_DAREDEVIL_ATTACK_3, LIFE_FOR_A_DAREDEVIL_ATTACK_4);

	LcAnimationDefinitionRef SUSPENDED_BELL_A1 = registerBellAnimation("a1", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_A2 = registerBellAnimation("a2", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_C1 = registerBellAnimation("c1", Set.of("right_arm", "body"));
	LcAnimationDefinitionRef SUSPENDED_BELL_FOLD = registerBellAnimation("fold", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_GROUND_CAST = registerBellAnimation("ground_cast", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_THROW = registerBellAnimation("throw", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_RECALL = registerBellAnimation("recall", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_CHARGE = registerBellAnimation("charge", Set.of("right_arm", "left_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_BRACE = registerBellAnimation("brace", Set.of("right_arm", "left_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_REEL = registerBellAnimation("reel", Set.of("right_arm"));
	LcAnimationDefinitionRef SUSPENDED_BELL_DIVE = registerBellAnimation("dive", Set.of("right_arm", "body"));
	LcAnimationDefinitionRef SUSPENDED_BELL_LAND = registerBellAnimation("land", Set.of("right_arm", "body"));
	LcAnimationDefinitionRef SUSPENDED_BELL_AIR_SWING = registerBellAnimation("air_swing", Set.of("right_arm", "left_leg"));
	LcAnimationDefinitionRef SUSPENDED_BELL_KICK = registerBellAnimation("kick", Set.of("right_arm", "right_leg"));
	LcAnimationDefinitionRef SUSPENDED_BELL_SPIN = registerBellAnimation("spin", Set.of("right_arm", "body"));

	public static void init() {
	}

	private static LcAnimationDefinitionRef registerSolemnHeld(String clip) {
		return registerHeld("equipment/solemn_lament/" + clip, Lobecorp.id("entity/player/solemn_lament"), clip);
	}

	private static LcAnimationDefinitionRef registerHeld(String path, Identifier animation, String clip) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, animation, clip)
						.playerAnimation(LcPlayerAnimationPolicy.fullOverride()
								.withLayer(PlayerAnimationLayers.REGULAR)
								.withFadeTicks(4, 4)
								.withShortestRotationTransitions()
								.withFirstPersonArms(true))
						.build());
	}

	private static LcAnimationDefinitionRef registerBellAnimation(String clip, Set<String> bones) {
		return LcAnimationDefinitions.register(Lobecorp.id("equipment/suspended_bell/player/" + clip), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id("entity/player/suspended_bell_player"), clip)
						.playerAnimation(LcPlayerAnimationPolicy.fullOverride()
								.withBones(bones)
								.withLayer(PlayerAnimationLayers.ACTION)
								.withChannels(Set.of(LcPlayerAnimationPolicy.Channel.ROTATION))
								.withFadeTicks(2, 4)
								.withShortestRotationTransitions()
								.withFirstPersonArms(true))
						.build());
	}

	private static LcAnimationDefinitionRef registerImported(String path, Identifier animation, String clip, Set<String> bones) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, animation, clip)
						.playerAnimation(LcPlayerAnimationPolicy.fullOverride()
								.withBones(bones)
								.withLayer(PlayerAnimationLayers.ACTION)
								.withFadeTicks(2, 4).withShortestRotationTransitions().withFirstPersonArms(true)).build());
	}

	private static LcAnimationDefinitionRef registerLifeAnimation(String key, String clip, int fadeIn, int fadeOut) {
		return LcAnimationDefinitions.register(Lobecorp.id(EQUIPMENT_PREFIX + LIFE_FOR_A_DAREDEVIL + "/" + key), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id(ENTITY_PLAYER_PREFIX + LIFE_FOR_A_DAREDEVIL), clip)
						.playerAnimation(LcPlayerAnimationPolicy.fullOverride().withLayer(PlayerAnimationLayers.ACTION)
								.withFadeTicks(fadeIn, fadeOut).withShortestRotationTransitions().withFirstPersonArms(true))
						.rootMotion(LcRootMotion.velocity("root", Set.of(LcRootMotion.Axis.X, LcRootMotion.Axis.Z), true))
						.onStop(LcRootMotion::stopVelocity).build());
	}

}

