package org.unitego.lobecorp.client.attachment;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.animation.LcClientAnimationResources;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/// 玩家适配只导出已完成混合的原版模型节点，通用附着核心不依赖玩家模型。
public class LcPlayerRenderAnchors {
	public static final Identifier PROVIDER = Lobecorp.id("player");
	public static final String BACK = "back";
	public static final String LEFT_HAND = "left_hand";
	public static final String RIGHT_HAND = "right_hand";
	public static final ContextKey<UUID> SOURCE = new ContextKey<>(Lobecorp.id("attachment_player_source"));

	public static LcRenderAnchorContext context(PlayerModel model, AvatarRenderState state, UUID source,
	                                            PoseStack poses, Matrix4fc worldFromRender, Identifier view,
	                                            Set<String> visibleNodes) {
		var rig = LcClientAnimationResources.playerRig();
		if (rig == null) {
			return new LcRenderAnchorContext(PROVIDER, source, state.id, view, worldFromRender, Map.of(), visibleNodes);
		}
		var nodes = new LinkedHashMap<String, Matrix4fc>();
		poses.pushPose();
		try {
			model.root().translateAndRotate(poses);
			model.body.translateAndRotate(poses);
			poses.translate(0, 0, rig.backDepthBlocks());
			nodes.put(BACK, new Matrix4f(poses.last().pose()));
		} finally {
			poses.popPose();
		}

		for (var arm : HumanoidArm.values()) {
			poses.pushPose();
			try {
				model.translateToHand(state, arm, poses);
				poses.mulPose(new Matrix4f(rig.grip(arm == HumanoidArm.LEFT)));
				nodes.put(handNode(arm), new Matrix4f(poses.last().pose()));
			} finally {
				poses.popPose();
			}
		}

		return new LcRenderAnchorContext(PROVIDER, source, state.id, view, worldFromRender, Map.copyOf(nodes), visibleNodes);
	}

	public static String handNode(HumanoidArm arm) {
		return arm == HumanoidArm.RIGHT ? RIGHT_HAND : LEFT_HAND;
	}
}
