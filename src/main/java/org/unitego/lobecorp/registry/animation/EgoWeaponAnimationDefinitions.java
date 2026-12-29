package org.unitego.lobecorp.registry.animation;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponAttackAnimation;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.LcBoneMask;
import org.unitego.lobecorp.animation.behavior.LcBonePitchBehavior;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationSources;
import org.unitego.lobecorp.animation.player.LcPlayerBoneGroups;
import org.unitego.lobecorp.animation.player.PlayerAnimationLayers;
import org.unitego.seedoflight.api.animation.player.LcPlayerRig;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip.Channel;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;

public interface EgoWeaponAnimationDefinitions {
	DataTicket<Double> MOVEMENT_LEG_WEIGHT = DataTicket.create("lobecorp:movement_leg_weight", Double.class);
	Identifier PLAYER_MODEL = LcPlayerRig.MODEL_ID;
	String SUSPENDED_BELL = "suspended_bell";
	String LIFE_FOR_A_DAREDEVIL = "life_for_a_daredevil";
	String MIMICRY = "mimicry_weapon";
	Identifier MIMICRY_ANIMATION = Lobecorp.id("entity/player/mimicry_weapon");
	LcAnimationDefinitionRef MIMICRY_IDLE = registerHeld("equipment/mimicry_weapon/combat_idle", MIMICRY_ANIMATION, "combat_idle");
	LcAnimationDefinitionRef MIMICRY_GUARD_START = registerMimicry("guard_start");
	LcAnimationDefinitionRef MIMICRY_GUARD_HOLD = registerMimicry("guard_hold");
	LcAnimationDefinitionRef MIMICRY_PUSH = registerMimicry("push");
	LcAnimationDefinitionRef MIMICRY_COUNTER = registerMimicry("counter");
	LcAnimationDefinitionRef MIMICRY_COUNTER_FOLLOW_UP = registerMimicry("counter_follow_up");
	LcAnimationDefinitionRef MIMICRY_HEAVY = registerMimicry("heavy_attack");
	LcAnimationDefinitionRef MIMICRY_LIGHT_1 = registerMimicry("light_attack_1");
	LcAnimationDefinitionRef MIMICRY_LIGHT_2 = registerMimicry("light_attack_2");
	LcAnimationDefinitionRef MIMICRY_LIGHT_3 = registerMimicry("light_attack_3");
	LcAnimationDefinitionRef MIMICRY_IDLE_LEFT = mirrorMimicry("combat_idle_left", MIMICRY_IDLE);
	LcAnimationDefinitionRef MIMICRY_GUARD_START_LEFT = mirrorMimicry("guard_start_left", MIMICRY_GUARD_START);
	LcAnimationDefinitionRef MIMICRY_GUARD_HOLD_LEFT = mirrorMimicry("guard_hold_left", MIMICRY_GUARD_HOLD);
	LcAnimationDefinitionRef MIMICRY_PUSH_LEFT = mirrorMimicry("push_left", MIMICRY_PUSH);
	LcAnimationDefinitionRef MIMICRY_COUNTER_LEFT = mirrorMimicry("counter_left", MIMICRY_COUNTER);
	LcAnimationDefinitionRef MIMICRY_COUNTER_FOLLOW_UP_LEFT = mirrorMimicry("counter_follow_up_left", MIMICRY_COUNTER_FOLLOW_UP);
	LcAnimationDefinitionRef MIMICRY_HEAVY_LEFT = mirrorMimicry("heavy_attack_left", MIMICRY_HEAVY);
	LcAnimationDefinitionRef MIMICRY_LIGHT_1_LEFT = mirrorMimicry("light_attack_1_left", MIMICRY_LIGHT_1);
	LcAnimationDefinitionRef MIMICRY_LIGHT_2_LEFT = mirrorMimicry("light_attack_2_left", MIMICRY_LIGHT_2);
	LcAnimationDefinitionRef MIMICRY_LIGHT_3_LEFT = mirrorMimicry("light_attack_3_left", MIMICRY_LIGHT_3);
	String ENTITY_PLAYER_PREFIX = "entity/player/";
	String EQUIPMENT_PREFIX = "equipment/";
	/// 爱与恨单次出招固定使用的瞄准俯仰，单位为度。
	String LOVE_AND_HATE_AIM_PITCH = "v.love_and_hate_aim_pitch";

	LcAnimationDefinitionRef SUSPENDED_BELL_HEAD = LcAnimationDefinitions.register(Lobecorp.id(EQUIPMENT_PREFIX + SUSPENDED_BELL + "/head"), () ->
			LcAnimationDefinition.wrap(Lobecorp.id(EQUIPMENT_PREFIX + SUSPENDED_BELL),
					Lobecorp.id(EQUIPMENT_PREFIX + SUSPENDED_BELL), "idle").build());
	LcAnimationDefinitionRef SOLEMN_SINGLE_AIM = solemnAction("single_fire_1", PlayerAnimationLayers.POSTURE);
	LcAnimationDefinitionRef SOLEMN_SINGLE_SHOT = solemnAction("single_fire_2", PlayerAnimationLayers.ACTION);
	LcAnimationDefinitionRef SOLEMN_SINGLE_END = solemnAction("single_fire_3", PlayerAnimationLayers.POSTURE);
	LcAnimationDefinitionRef SOLEMN_LEFT_AIM = solemnMirror("single_fire_1_mirrored", SOLEMN_SINGLE_AIM);
	LcAnimationDefinitionRef SOLEMN_LEFT_SHOT = solemnMirror("single_fire_2_mirrored", SOLEMN_SINGLE_SHOT);
	LcAnimationDefinitionRef SOLEMN_LEFT_END = solemnMirror("single_fire_3_mirrored", SOLEMN_SINGLE_END);
	LcAnimationDefinitionRef SOLEMN_DOUBLE_AIM = solemnAction("double_fire_1", PlayerAnimationLayers.POSTURE);
	LcAnimationDefinitionRef SOLEMN_DOUBLE_SHOT = solemnAction("double_fire_2", PlayerAnimationLayers.ACTION);
	LcAnimationDefinitionRef SOLEMN_DOUBLE_END = solemnAction("double_fire_3", PlayerAnimationLayers.POSTURE);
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
	LcAnimationDefinitionRef LOVE_AND_HATE_FIRST = loveAndHateAttack("staff_double_strike1", "staff_double_strike1");
	LcAnimationDefinitionRef LOVE_AND_HATE_SECOND = loveAndHateAttack("staff_double_strike2", "staff_double_strike2");
	LcAnimationDefinitionRef LOVE_AND_HATE_SPECIAL = loveAndHateAttack("staff_special", "staff_to_pistol");
	LcAnimationDefinitionRef LOVE_AND_HATE_FIRST_LEFT = loveAndHateMirror("staff_double_strike1_mirrored", LOVE_AND_HATE_FIRST);
	LcAnimationDefinitionRef LOVE_AND_HATE_SECOND_LEFT = loveAndHateMirror("staff_double_strike2_mirrored", LOVE_AND_HATE_SECOND);
	LcAnimationDefinitionRef LOVE_AND_HATE_SPECIAL_LEFT = loveAndHateMirror("staff_special_mirrored", LOVE_AND_HATE_SPECIAL);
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
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_1 = aimedAction("magic_bullet", "fire1", PlayerAnimationLayers.POSTURE);
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_2 = aimedAction("magic_bullet", "fire2", PlayerAnimationLayers.ACTION);
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_3 = aimedAction("magic_bullet", "fire3", PlayerAnimationLayers.POSTURE);
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_1_LEFT = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/magic_bullet/fire1_mirrored"), MAGIC_BULLET_FIRE_1, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_2_LEFT = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/magic_bullet/fire2_mirrored"), MAGIC_BULLET_FIRE_2, LcAnimationMirrors.PLAYER);
	LcAnimationDefinitionRef MAGIC_BULLET_FIRE_3_LEFT = LcAnimationDefinitions.registerMirrored(
			Lobecorp.id("equipment/magic_bullet/fire3_mirrored"), MAGIC_BULLET_FIRE_3, LcAnimationMirrors.PLAYER);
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

	HandedMotion AXE_CHOP = meleeSwing("axe_chop");
	HandedMotion CLUB_STRIKE = meleeSwing("club_strike");
	HandedMotion DAREDEVIL_OPENING = mirrorMotion(LIFE_FOR_A_DAREDEVIL_ATTACK_0);
	HandedMotion DAREDEVIL_SECOND = mirrorMotion(LIFE_FOR_A_DAREDEVIL_ATTACK_1);
	HandedMotion DAREDEVIL_THIRD = mirrorMotion(LIFE_FOR_A_DAREDEVIL_ATTACK_2);
	HandedMotion DAREDEVIL_FOURTH = mirrorMotion(LIFE_FOR_A_DAREDEVIL_ATTACK_3);
	HandedMotion DAREDEVIL_FIFTH = mirrorMotion(LIFE_FOR_A_DAREDEVIL_ATTACK_4);
	HandedMotion DAREDEVIL_SPECIAL = mirrorMotion(LIFE_FOR_A_DAREDEVIL_SPECIAL);
	List<HandedMotion> DAREDEVIL_COMBO = List.of(DAREDEVIL_OPENING, DAREDEVIL_SECOND, DAREDEVIL_THIRD,
			DAREDEVIL_FOURTH, DAREDEVIL_FIFTH);
	List<LcAnimationDefinitionRef> LIFE_FOR_A_DAREDEVIL_ATTACKS = DAREDEVIL_COMBO.stream().map(HandedMotion::right).toList();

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

	private static LcAnimationDefinitionRef loveAndHateAttack(String name, String clip) {
		return LcAnimationDefinitions.register(Lobecorp.id("equipment/love_and_hate/" + name), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id("entity/player/love_and_hate"), clip)
						.poseSampler((pose, _, parameters, _, _) ->
								pitchArms(pose, parameters.getOrDefault(LOVE_AND_HATE_AIM_PITCH, 0.0).floatValue()))
						.poseChannels(LcPlayerBoneGroups.ARMS, Set.of(Channel.ROTATION))
						.playerAnimation(weaponPose(PlayerAnimationLayers.ACTION, 2, 4))
						.build());
	}

	private static LcAnimationDefinitionRef loveAndHateMirror(String name, LcAnimationDefinitionRef source) {
		return LcAnimationDefinitions.registerMirrored(Lobecorp.id("equipment/love_and_hate/" + name), source, LcAnimationMirrors.PLAYER);
	}

	private static LcAnimationDefinitionRef registerSolemnHeld(String clip) {
		return registerHeld("equipment/solemn_lament/" + clip, Lobecorp.id("entity/player/solemn_lament"), clip);
	}

	private static LcAnimationDefinitionRef solemnAction(String clip, Identifier layer) {
		return aimedAction("solemn_lament", clip, layer);
	}

	private static LcAnimationDefinitionRef aimedAction(String weapon, String clip, Identifier layer) {
		return LcAnimationDefinitions.register(Lobecorp.id(EQUIPMENT_PREFIX + weapon + "/" + clip), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id(ENTITY_PLAYER_PREFIX + weapon), clip)
						.poseSampler((queries, pose) -> pitchArms(pose, (float) queries.get("q.head_x_rotation")))
						.poseChannels(LcPlayerBoneGroups.ARMS, Set.of(Channel.ROTATION))
						.boneMask(LcBoneMask.weighted(LcPlayerBoneGroups.LEGS, state -> state.getOrDefaultGeckolibData(MOVEMENT_LEG_WEIGHT, 1.0)))
						.playerAnimation(weaponPose(layer, 2, 4)).build());
	}

	private static LcSkeletalPose pitchArms(LcSkeletalPose pose, float pitch) {
		var pitched = LcBonePitchBehavior.applyPitch(pose, "right_arm", pitch);
		return LcBonePitchBehavior.applyPitch(pitched, "left_arm", pitch);
	}

	private static LcAnimationDefinitionRef solemnMirror(String name, LcAnimationDefinitionRef source) {
		return LcAnimationDefinitions.registerMirrored(Lobecorp.id("equipment/solemn_lament/" + name), source, LcAnimationMirrors.PLAYER);
	}

	private static LcAnimationDefinitionRef registerHeld(String path, Identifier animation, String clip) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, animation, clip)
						.playerAnimation(weaponPose(PlayerAnimationLayers.REGULAR, 4, 4))
						.build());
	}

	private static LcAnimationDefinitionRef registerMimicry(String clip) {
		return LcAnimationDefinitions.register(Lobecorp.id("equipment/" + MIMICRY + "/" + clip), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, MIMICRY_ANIMATION, clip)
						.playerAnimation(weaponPose(PlayerAnimationLayers.ACTION, 1, 2))
						.build());
	}

	private static LcAnimationDefinitionRef mirrorMimicry(String clip, LcAnimationDefinitionRef source) {
		return LcAnimationDefinitions.registerMirrored(Lobecorp.id("equipment/" + MIMICRY + "/" + clip), source,
				LcAnimationMirrors.PLAYER);
	}

	private static LcAnimationDefinitionRef registerBellAnimation(String clip, Set<String> bones) {
		return LcAnimationDefinitions.register(Lobecorp.id("equipment/suspended_bell/player/" + clip), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id("entity/player/suspended_bell_player"), clip)
						.playerAnimation(weaponPose(PlayerAnimationLayers.ACTION, 2, 4)
								.withBones(bones)
								.withChannels(Set.of(Channel.ROTATION)))
						.build());
	}

	private static LcAnimationDefinitionRef registerImported(String path, Identifier animation, String clip, Set<String> bones) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, animation, clip)
						.playerAnimation(weaponPose(PlayerAnimationLayers.ACTION, 2, 4).withBones(bones)).build());
	}

	private static LcAnimationDefinitionRef registerLifeAnimation(String key, String clip, int fadeIn, int fadeOut) {
		return LcAnimationDefinitions.register(Lobecorp.id(EQUIPMENT_PREFIX + LIFE_FOR_A_DAREDEVIL + "/" + key), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id(ENTITY_PLAYER_PREFIX + LIFE_FOR_A_DAREDEVIL), clip)
						.playerAnimation(weaponPose(PlayerAnimationLayers.ACTION, fadeIn, fadeOut))
						.rootMotion(LcRootMotion.velocity("root", Set.of(LcRootMotion.Axis.X, LcRootMotion.Axis.Z), true))
						.onStop(LcRootMotion::stopVelocity).build());
	}

	private static HandedMotion meleeSwing(String clip) {
		return mirrorMotion(LcAnimationDefinitions.register(Lobecorp.id("equipment/weapon_family/" + clip), () ->
				LcAnimationDefinition.wrap(PLAYER_MODEL, Lobecorp.id("entity/player/weapon_family"), clip)
						.playerAnimation(weaponPose(PlayerAnimationLayers.ACTION, 1, 2)
								.withBones(Set.of("right_arm", "right_item"))).build()));
	}

	private static HandedMotion mirrorMotion(LcAnimationDefinitionRef right) {
		var left = LcAnimationDefinitions.registerMirrored(right.id().withSuffix("_left"), right, LcAnimationMirrors.PLAYER);
		return new HandedMotion(right, left);
	}

	private static LcPlayerAnimationPolicy weaponPose(Identifier layer, int fadeIn, int fadeOut) {
		return LcPlayerAnimationPolicy.fullOverride()
				.withLayer(layer)
				.withSources(Map.of(LcPlayerAnimationSources.VANILLA_LOOK, 1.0))
				.withFadeTicks(fadeIn, fadeOut)
				.withShortestRotationTransitions()
				.withFirstPersonArms(true);
	}

	public record HandedMotion(LcAnimationDefinitionRef right, LcAnimationDefinitionRef left) implements IWeaponAttackAnimation {
		@Override
		public LcAnimationDefinitionRef select(Player player, InteractionHand hand) {
			return forArm(LcHeldItemTrack.arm(player, hand));
		}

		public LcAnimationDefinitionRef forArm(HumanoidArm arm) {
			return arm == HumanoidArm.LEFT ? left : right;
		}
	}

}

