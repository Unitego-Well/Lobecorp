package org.unitego.lobecorp.client.animation.player;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Vector3f;
import org.unitego.lobecorp.registry.client.entity.LcDebugEntries;


public class PlayerBoneDebugRenderer {
	public static boolean enabled() {
		return LcDebugEntries.isEnabled(LcDebugEntries.PLAYER_BONES);
	}
	public static void submit(PlayerModel model, PoseStack poses, SubmitNodeCollector collector) {
		var root = model.root();
		root.visit(poses, (partPose, path, _, cube) -> {
			if (!root.visible || !visiblePath(root, path)) {
				return;
			}
			var captured = new PoseStack();
			captured.last().set(partPose);
			collector.submitCustomGeometry(captured, RenderTypes.lines(), (pose, buffer) -> {
				for (int axis = 1; axis <= 4; axis <<= 1) {
					var normal = new Vector3f(axis == 1 ? 1 : 0, axis == 2 ? 1 : 0, axis == 4 ? 1 : 0);
					for (int corner = 0; corner < 8; corner++) {
						if ((corner & axis) != 0) {
							continue;
						}
						for (var endpoint : new int[]{corner, corner | axis}) {
							buffer.addVertex(pose, coordinate(cube.minX, cube.maxX, endpoint, 1),
									coordinate(cube.minY, cube.maxY, endpoint, 2), coordinate(cube.minZ, cube.maxZ, endpoint, 4))
									.setColor(0xFFFFFF00).setNormal(pose, normal).setLineWidth(1);
						}
					}
				}
			});
		});
	}

	private static boolean visiblePath(ModelPart root, String path) {
		if (path.isEmpty()) {
			return !root.skipDraw;
		}
		var part = root;
		for (var name : path.substring(1).split("/")) {
			if (!part.hasChild(name)) {
				return false;
			}
			part = part.getChild(name);
			if (!part.visible) {
				return false;
			}
		}
		return !part.skipDraw;
	}

	private static float coordinate(float minimum, float maximum, int corner, int axis) {
		return ((corner & axis) == 0 ? minimum : maximum) / 16;
	}
}
