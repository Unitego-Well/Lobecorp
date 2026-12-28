package org.unitego.lobecorp.client.item.armor;

import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.animation.LcEquipmentPose;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitSpec.Appearance;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.List;
import java.util.Map;

public class EgoArmorRenderer extends GeoArmorRenderer<EgoArmorSuitItem, HumanoidRenderState> implements ICurioRenderer {
	private static final ContextKey<Boolean> SLIM_ARMS = new ContextKey<>(Lobecorp.id("ego_armor_slim_arms"));
	private static final List<String> ARMOR_BONES = List.of(
			"armorHead", "armorBody", "armorPants",
			"armorRightArm", "armorLeftArm", "armorFineRightArm", "armorFineLeftArm",
			"armorRightLeg", "armorLeftLeg", "armorRightBoot", "armorLeftBoot");

	public EgoArmorRenderer(Appearance appearance) {
		super(new GeoModel<>() {
			@Override
			public Identifier getModelResource(GeoRenderState state) {
				return appearance.geometry();
			}

			@Override
			public Identifier getTextureResource(GeoRenderState state) {
				return appearance.texture();
			}

			@Override
			public Identifier getAnimationResource(EgoArmorSuitItem item) {
				// 来源护甲没有动画；该资源仅为空 animations 元数据适配。
				return appearance.geometry();
			}
		});
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<HumanoidRenderState> pass) {
		var captured = pass.renderState().getGeckolibData(LcDataTickets.EQUIPMENT_POSE);
		if (captured != null) {
			var root = captured.get("root").pose();
			var poses = pass.poseStack();
			poses.translate(root.x() / 16, root.y() / 16, root.z() / 16);
			poses.mulPose(new Quaternionf().rotationZYX(root.zRot(), root.yRot(), root.xRot()));
			poses.scale(root.xScale(), root.yScale(), root.zScale());
		}
		super.adjustRenderPose(pass);
	}

	@Override
	public List<ArmorSegment> getSegmentsForSlot(HumanoidRenderState state, EquipmentSlot slot) {
		return slot == EquipmentSlot.LEGS
				? List.of(ArmorSegment.CHEST, ArmorSegment.LEFT_LEG, ArmorSegment.RIGHT_LEG)
				: super.getSegmentsForSlot(state, slot);
	}

	@Override
	public String getBoneNameForSegment(HumanoidRenderState state, ArmorSegment segment) {
		boolean slim = Boolean.TRUE.equals(state.getRenderData(SLIM_ARMS)) || usesSlimArms(state);
		return switch (segment) {
			case CHEST -> state.getGeckolibData(CURRENT_SLOT) == EquipmentSlot.LEGS ? "armorPants" : "armorBody";
			case LEFT_ARM -> slim ? "armorFineLeftArm" : "armorLeftArm";
			case RIGHT_ARM -> slim ? "armorFineRightArm" : "armorRightArm";
			default -> super.getBoneNameForSegment(state, segment);
		};
	}

	private static boolean usesSlimArms(LivingEntityRenderState state) {
		return state instanceof AvatarRenderState avatar && avatar.skin.model() == PlayerModelType.SLIM;
	}

	@Override
	public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
			ItemStack stack, SlotContext slot, PoseStack poses, SubmitNodeCollector collector, int light,
			S state, RenderLayerParent<S, M> parent, EntityRendererProvider.Context context, float yaw, float pitch) {
		if (!(parent.getModel() instanceof HumanoidModel<?> model)
				|| !(stack.getItem() instanceof EgoArmorSuitItem item)) {
			return;
		}

		var captured = LcEquipmentPose.capture(model);
		var camera = Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
		float partialTick = Math.clamp(state.ageInTicks - slot.entity().tickCount, 0, 1);
		for (var segment : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
			var data = new RenderData(stack, segment, slot.entity(), model);
			var renderState = new HumanoidRenderState();
			renderState.ageInTicks = state.ageInTicks;
			renderState.setRenderData(SLIM_ARMS, usesSlimArms(state));
			fillRenderState(item, data, renderState, partialTick);
			renderState.addGeckolibData(LcDataTickets.EQUIPMENT_POSE, captured);
			renderState.addGeckolibData(DataTickets.PACKED_LIGHT, light);
			poses.pushPose();
			try {
				performRenderPass(renderState, poses, collector, camera, List.of());
			} finally {
				poses.popPose();
			}
		}
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
		applyPose(pass, snapshots, pass.renderState().getGeckolibData(LcDataTickets.EQUIPMENT_POSE));
	}

	private void applyPose(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots,
	                       @Nullable Map<String, LcEquipmentPose.Part> captured) {
		ARMOR_BONES.forEach(name -> snapshots.ifPresent(name, snapshot ->
				snapshot.skipRender(true)
						.skipChildrenRender(true)));

		var state = pass.renderState();
		var base = state.getGeckolibData(BASE_MODEL);
		var slot = state.getGeckolibData(CURRENT_SLOT);
		if (base == null || slot == null) {
			return;
		}

		// Gecko 按选中的护甲子骨独立提交，直接映射当前父模型姿态，
		// 不沿源模型的 biped* 祖先重复叠加，也不修改共享骨骼或重新 setupAnim。
		for (var segment : getSegmentsForSlot(state, slot)) {
			var part = segment.modelPartGetter.apply(base);
			var key = switch (segment) {
				case HEAD -> "head";
				case CHEST -> "body";
				case LEFT_ARM -> "left_arm";
				case RIGHT_ARM -> "right_arm";
				case LEFT_LEG, LEFT_FOOT -> "left_leg";
				case RIGHT_LEG, RIGHT_FOOT -> "right_leg";
			};
			var pose = captured == null ? part.storePose() : captured.get(key).pose();
			boolean visible = captured == null ? part.visible : captured.get(key).visible();
			var position = segment.modelPartMatcher.apply(new Vector3f(pose.x(), pose.y(), pose.z()));
			snapshots.ifPresent(getBoneNameForSegment(state, segment), snapshot ->
					snapshot.setRotX(-pose.xRot())
							.setRotY(-pose.yRot())
							.setRotZ(pose.zRot())
							.setTranslateX(position.x)
							.setTranslateY(position.y)
							.setTranslateZ(position.z)
							.setScaleX(pose.xScale())
							.setScaleY(pose.yScale())
							.setScaleZ(pose.zScale())
							.skipRender(!visible)
							.skipChildrenRender(!visible));
		}
	}
}
