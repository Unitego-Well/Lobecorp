package org.unitego.lobecorp.client.item.curio;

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
import org.unitego.lobecorp.client.animation.LcEquipmentPose;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.unitego.egocurios.EgoCurios;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.List;
import java.util.HashMap;
import org.joml.Quaternionf;

/// 复用GeckoLib护甲骨骼适配与Curios渲染回调，使用提交阶段的父模型姿态。
public class GeoCurioRenderer extends GeoArmorRenderer<EgoCurioItem, HumanoidRenderState> implements ICurioRenderer {
	private final Identifier modelFile;
	private final Identifier textureFile;

	public GeoCurioRenderer(String path) {
		super(new GeoModel<>() {
			@Override
			public Identifier getModelResource(GeoRenderState state) {
				return EgoCurios.id("curio/" + path);
			}

			@Override
			public Identifier getTextureResource(GeoRenderState state) {
				return EgoCurios.id("geckolib/textures/curio/" + path + ".png");
			}

			@Override
			public Identifier getAnimationResource(EgoCurioItem item) {
				return EgoCurios.id("curio/" + path);
			}
		});
		modelFile = EgoCurios.id("geckolib/models/curio/" + path + ".geo.json");
		textureFile = EgoCurios.id("geckolib/textures/curio/" + path + ".png");
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
		var state = pass.renderState();
		var base = state.getGeckolibData(BASE_MODEL);
		var captured = state.getGeckolibData(LcDataTickets.EQUIPMENT_POSE);
		var slot = state.getGeckolibData(CURRENT_SLOT);
		if (base == null || slot == null) {
			return;
		}

		for (var segment : getSegmentsForSlot(state, slot)) {
			snapshots.get(getBoneNameForSegment(state, segment)).ifPresent(snapshot -> {
				var part = segment.modelPartGetter.apply(base);
				var frozen = captured == null ? null : captured.get(getBoneNameForSegment(state, segment));
				var pose = frozen == null ? part.storePose() : frozen.pose();
				boolean visible = frozen == null ? part.visible : frozen.visible();
				var pos = segment.modelPartMatcher.apply(new Vector3f(pose.x(), pose.y(), pose.z()));
				snapshot.setRotX(-pose.xRot()).setRotY(-pose.yRot()).setRotZ(pose.zRot())
						.setTranslateX(pos.x).setTranslateY(pos.y).setTranslateZ(pos.z)
						.setScaleX(pose.xScale()).setScaleY(pose.yScale()).setScaleZ(pose.zScale())
						.skipRender(!visible).skipChildrenRender(!visible);
			});
		}
	}

	protected void addCurioRenderData(SlotContext context, HumanoidRenderState state) {
	}

	protected boolean hasResources(ResourceManager resources) {
		return resources.getResource(modelFile).isPresent() && resources.getResource(textureFile).isPresent();
	}

	@Override
	public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
			ItemStack stack, SlotContext context, PoseStack poses, SubmitNodeCollector collector, int light,
			S state, RenderLayerParent<S, M> parent, EntityRendererProvider.Context rendererContext, float yaw, float pitch) {
		if (!(parent.getModel() instanceof HumanoidModel<?> model) || !(stack.getItem() instanceof EgoCurioItem item)) {
			return;
		}

		var resources = Minecraft.getInstance().getResourceManager();
		if (!hasResources(resources)) {
			return;
		}

		boolean head = switch (item.slot()) {
			case EgoCurioSlots.HEADWEAR, EgoCurioSlots.HEAD, EgoCurioSlots.HINDBRAIN, EgoCurioSlots.EYE,
					EgoCurioSlots.FACE, EgoCurioSlots.CHEEK, EgoCurioSlots.MASK, EgoCurioSlots.MOUTH -> true;
			default -> false;
		};
		var data = new RenderData(stack, head ? EquipmentSlot.HEAD : EquipmentSlot.CHEST, context.entity(), model);
		var renderState = new HumanoidRenderState();
		renderState.ageInTicks = state.ageInTicks;
		float partialTick = Math.clamp(state.ageInTicks - context.entity().tickCount, 0, 1);
		fillRenderState(item, data, renderState, partialTick);
		var captured = new HashMap<String, LcEquipmentPose.Part>();
		for (var segment : getSegmentsForSlot(renderState, data.slot())) {
			var name = getBoneNameForSegment(renderState, segment);
			var part = segment.modelPartGetter.apply(model);
			captured.put(name, new LcEquipmentPose.Part(part.storePose(), part.visible));
		}
		renderState.addGeckolibData(LcDataTickets.EQUIPMENT_POSE, Map.copyOf(captured));
		var root = model.root().storePose();
		renderState.addGeckolibData(DataTickets.PACKED_LIGHT, light);
		renderState.addGeckolibData(LcDataTickets.CURIO_SLOT, context.identifier());
		addCurioRenderData(context, renderState);
		var camera = Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
		poses.pushPose();
		try {
			poses.translate(root.x() / 16, root.y() / 16, root.z() / 16);
			poses.mulPose(new Quaternionf().rotationZYX(root.zRot(), root.yRot(), root.xRot()));
			poses.scale(root.xScale(), root.yScale(), root.zScale());
			performRenderPass(renderState, poses, collector, camera, List.of());
		} finally {
			poses.popPose();
		}
	}
}
