package org.unitego.lobecorp.registry.animation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.definition.LcAnimationDefinition;
import org.unitego.lobecorp.animation.demo.LcAnimationDemo;
import org.unitego.lobecorp.animation.demo.LcAnimationDemoSession;
import org.unitego.lobecorp.animation.demo.LcPlayerAnimationDemo;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationSources;
import org.unitego.lobecorp.animation.runtime.LcAnimationContext;
import org.unitego.lobecorp.world.item.animation.LcItemAnimationSession;

import java.util.Map;
import java.util.function.Supplier;

public interface LcAnimationExampleDefinitions {
	LcAnimationDefinitionRef ATTACHMENT_DRAW = register("example/attachment_draw", LcAnimationExampleDefinitions::create);
	LcAnimationDefinitionRef ITEM_POSE = register("example/item_pose", LcAnimationExampleDefinitions::createItem);
	LcAnimationDefinitionRef PLAYER_OVERRIDE = register("example/player_override", () -> createPlayer(LcPlayerAnimationDemo.Mode.OVERRIDE));
	LcAnimationDefinitionRef PLAYER_IDLE = register("example/player_idle", () -> createPlayer(LcPlayerAnimationDemo.Mode.IDLE));
	LcAnimationDefinitionRef PLAYER_DYNAMIC = register("example/player_dynamic", () -> createPlayer(LcPlayerAnimationDemo.Mode.DYNAMIC));
	String HEAD_ROTATION = "math.sin(q.anim_time * 90) * q.example_flourish";

	public static void init() {
	}

	private static LcAnimationDefinitionRef register(String path, Supplier<LcAnimationDefinition> definition) {
		return LcAnimationDefinitions.register(Lobecorp.id(path), definition);
	}

	private static LcAnimationDefinition createPlayer(LcPlayerAnimationDemo.Mode mode) {
		var policy = mode == LcPlayerAnimationDemo.Mode.IDLE
				? LcPlayerAnimationDemo.idlePolicy() : LcPlayerAnimationDemo.overridePolicy();
		var definition = LcAnimationDefinition.wrap(LcPlayerAnimationDemo.MODEL_ID,
						LcPlayerAnimationDemo.ANIMATION_ID, LcPlayerAnimationDemo.ANIMATION_NAME)
				.playerAnimation(policy).onStop(LcPlayerAnimationDemo::finish);

		if (mode == LcPlayerAnimationDemo.Mode.DYNAMIC) {
			definition.at(LcPlayerAnimationDemo.MIX_TIME,
					instance -> {
						var current = instance.playerPolicy();
						if (current != null) {
							instance.setPlayerPolicy(current.withSources(Map.of(LcPlayerAnimationSources.VANILLA_IDLE, 1.0)));
						}
					});
		}

		return definition.build();
	}

	private static LcAnimationDefinition createItem() {
		return LcAnimationDefinition.wrap(LcItemAnimationSession.DEFINITION_ID, LcItemAnimationSession.DEFINITION_ID,
						LcItemAnimationSession.ANIMATION_NAME)
				.onTick(LcItemAnimationSession::tick).onStop(LcItemAnimationSession::finish).build();
	}

	private static LcAnimationDefinition create() {
		return LcAnimationDefinition.wrap(LcAnimationDemo.MODEL_ID, LcAnimationDemo.ANIMATION_ID,
						LcAnimationDemo.ANIMATION_NAME)
				.editAnimation(LcAnimationExampleDefinitions::addHeadRotation)
				.editAnimation(LcAnimationExampleDefinitions::addPlayerDraw)
				.query(LcAnimationDemo.FLOURISH_QUERY, LcAnimationExampleDefinitions::flourish)
				.onTick(LcAnimationDemoSession::tick)
				.at(0, LcAnimationDemoSession::attachBlade)
				.at(LcAnimationDemo.HAND_TIME, LcAnimationDemoSession::moveToHand)
				.at(LcAnimationDemo.WORLD_TIME, LcAnimationDemoSession::moveToWorld)
				.onStop(LcAnimationDemoSession::finish)
				.build();
	}

	private static double flourish(LcAnimationContext context) {
		return context.get(LcAnimationDemo.FLOURISH_PARAMETER);
	}

	private static void addPlayerDraw(JsonObject animation) {
		var position = animation.getAsJsonObject("animations").getAsJsonObject(LcAnimationDemo.ANIMATION_NAME)
				.getAsJsonObject("bones").getAsJsonObject(LcAnimationDemo.DRAW_BONE).getAsJsonObject("position");
		var end = new JsonArray();
		end.add(LcAnimationDemo.HAND_X_PARAMETER);
		end.add(LcAnimationDemo.HAND_Y_PARAMETER + " - " + LcAnimationDemo.BACK_Y_PARAMETER);
		end.add(LcAnimationDemo.BACK_Z_PARAMETER);
		position.add(Double.toString(LcAnimationDemo.HAND_TIME), end);
		position.add(Double.toString(LcAnimationDemo.DURATION_SECONDS), end.deepCopy());
	}

	private static void addHeadRotation(JsonObject animation) {
		var rotation = new JsonArray();
		rotation.add(0);
		rotation.add(HEAD_ROTATION);
		rotation.add(0);
		animation.getAsJsonObject("animations").getAsJsonObject(LcAnimationDemo.ANIMATION_NAME)
				.getAsJsonObject("bones").getAsJsonObject(LcAnimationDemo.HEAD_BONE).add("rotation", rotation);
	}
}
