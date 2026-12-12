package org.unitego.lobecorp.client.item.curio;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.unitego.lobecorp.registry.client.entity.LcDebugEntries;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;

import java.util.function.BiConsumer;
import org.unitego.lobecorp.client.animation.LcAnimationBoneAdapter;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.animation.LcGeckoResources;
import org.unitego.lobecorp.attachment.LcTransform;
import org.joml.Matrix4d;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;
import top.theillusivec4.curios.api.SlotContext;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;

public class ComprehensionBackCurioRenderer extends GeoCurioRenderer {
	public ComprehensionBackCurioRenderer(String itemPath) {
		super(itemPath);
		withRenderLayer(new GeoRenderLayer<EgoCurioItem, RenderData, HumanoidRenderState>(this) {
			@Override
			public void addPerBoneRender(RenderPassInfo<HumanoidRenderState> pass,
			                             BiConsumer<GeoBone, PerBoneRender<HumanoidRenderState>> consumer) {
				var level = Minecraft.getInstance().level;
				var animation = pass.renderState().getGeckolibData(LcDataTickets.CURIO_ANIMATION);
				if (level == null || animation == null || !pass.willRender()
						|| !LcDebugEntries.isEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
					return;
				}
				var snapshot = LcClientAnimations.snapshot(animation);
				if (snapshot == null) {
					return;
				}
				var skeleton = LcGeckoResources.skeleton(snapshot.content());
				String slot = pass.renderState().getGeckolibData(LcDataTickets.CURIO_SLOT);
				String hiddenSide = hiddenSide(slot);
				var hitboxes = level.getData(LcAttachmentTypes.HITBOX_LEVEL_DATA);
				for (var binding : hitboxes.clientBindings(animation)) {
					if (binding.bone().startsWith(hiddenSide + "_") || !(binding.size() instanceof BoxSize size)) {
						continue;
					}
					var offset = binding.offset().matrix();
					if (binding.locator() != null) {
						var bone = skeleton.bones().get(binding.bone());
						var locator = bone == null ? null : bone.locators().get(binding.locator());
						if (locator == null) {
							continue;
						}
						offset = skeleton.locatorOffset(binding.bone(), binding.locator()).mul(offset);
					}
					var local = new Matrix4f().rotationY((float) Math.PI).mul(new Matrix4f(offset)).rotateY((float) Math.PI);
					int color = hitboxes.isClientActive(binding.id()) ? 0xFFFF4040 : 0x80FFFFFF;
					pass.model().getBone(binding.bone()).ifPresent(bone -> consumer.accept(bone, (current, _, collector) -> {
						var poses = current.poseStack();
						poses.pushPose();
						try {
								var anchored = new Matrix4d(poses.last().pose()).mul(new Matrix4d(local));
								var rigid = LcTransform.fromMatrix(anchored);
								var dimensions = binding.scaleWithBone() ? size.enclosing(anchored, rigid.rotation()) : size;
								if (dimensions == null) {
									return;
								}
								poses.last().pose().translation((float) rigid.position().x, (float) rigid.position().y,
										(float) rigid.position().z).rotate(rigid.rotation());
								poses.last().normal().rotation(rigid.rotation());
							collector.submitCustomGeometry(poses, RenderTypes.lines(), (pose, buffer) -> {
								for (int axis = 1; axis <= 4; axis <<= 1) {
									var normal = new Vector3f(axis == 1 ? 1 : 0, axis == 2 ? 1 : 0, axis == 4 ? 1 : 0);
									for (int corner = 0; corner < 8; corner++) {
										if ((corner & axis) != 0) {
											continue;
										}
										for (var endpoint : new int[]{corner, corner | axis}) {
											buffer.addVertex(pose, extent(dimensions.width(), endpoint, 1),
													extent(dimensions.height(), endpoint, 2), extent(dimensions.depth(), endpoint, 4))
													.setColor(color).setNormal(pose, normal).setLineWidth(1);
										}
									}
								}
							});
						} finally {
							poses.popPose();
						}
					}));
				}
			}
		});
	}

	private static float extent(double size, int corner, int axis) {
		return (float) ((corner & axis) == 0 ? -size * 0.5 : size * 0.5);
	}

	private static String hiddenSide(String slot) {
		return EgoCurioSlots.identifier(EgoCurioSlots.LEFT_BACK).equals(slot) ? "left" : "right";
	}

	@Override
	protected boolean hasResources(ResourceManager resources) {
		return true;
	}

	@Override
	protected void addCurioRenderData(SlotContext context, HumanoidRenderState state) {
		var back = ComprehensionBack.find(context);
		var animation = back == null ? null : back.animation();
		if (animation != null) {
			state.addGeckolibData(LcDataTickets.CURIO_ANIMATION, animation);
		}
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
		var animation = pass.renderState().getGeckolibData(LcDataTickets.CURIO_ANIMATION);
		if (animation != null) {
			float partialTick = pass.renderState().getPartialTick();
			var pose = LcClientAnimations.visualPose(animation, partialTick);
			if (pose != null) {
				LcAnimationBoneAdapter.apply(pose, snapshots);
			}
		}
		super.adjustModelBonesForRender(pass, snapshots);
		String slot = pass.renderState().getGeckolibData(LcDataTickets.CURIO_SLOT);
		// 原模型左右骨骼命名反向；每件背饰只显示所在一侧。
		String hiddenSide = hiddenSide(slot);
		for (String height : new String[]{"upper", "middle", "lower"}) {
			snapshots.get(hiddenSide + "_" + height + "_tentacle_root").ifPresent(snapshot ->
					snapshot.setScaleX(0).setScaleY(0).setScaleZ(0));
		}
	}
}
