package org.unitego.lobecorp.client.item.equipment;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Vector3f;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;

import java.util.List;

public class EgoArmorRenderer extends GeoArmorRenderer<EgoArmorItem, HumanoidRenderState> {
	private static final List<String> ARMOR_BONES = List.of(
			"armorHead", "armorBody", "armorPants",
			"armorRightArm", "armorLeftArm", "armorFineRightArm", "armorFineLeftArm",
			"armorRightLeg", "armorLeftLeg", "armorRightBoot", "armorLeftBoot");

	public EgoArmorRenderer(String suit) {
		super(new GeoModel<>() {
			@Override
			public Identifier getModelResource(GeoRenderState state) {
				return Lobecorp.id("equipment/item/armor/" + suit);
			}

			@Override
			public Identifier getTextureResource(GeoRenderState state) {
				return Lobecorp.id("geckolib/textures/equipment/item/armor/" + suit + ".png");
			}

			@Override
			public Identifier getAnimationResource(EgoArmorItem item) {
				// 来源护甲没有动画；该资源仅为空 animations 元数据适配。
				return Lobecorp.id("equipment/item/armor/" + suit);
			}
		});
	}

	@Override
	public List<ArmorSegment> getSegmentsForSlot(HumanoidRenderState state, EquipmentSlot slot) {
		return slot == EquipmentSlot.LEGS
				? List.of(ArmorSegment.CHEST, ArmorSegment.LEFT_LEG, ArmorSegment.RIGHT_LEG)
				: super.getSegmentsForSlot(state, slot);
	}

	@Override
	public String getBoneNameForSegment(HumanoidRenderState state, ArmorSegment segment) {
		boolean slim = state instanceof AvatarRenderState avatar && avatar.skin.model() == PlayerModelType.SLIM;
		return switch (segment) {
			case CHEST -> state.getGeckolibData(CURRENT_SLOT) == EquipmentSlot.LEGS ? "armorPants" : "armorBody";
			case LEFT_ARM -> slim ? "armorFineLeftArm" : "armorLeftArm";
			case RIGHT_ARM -> slim ? "armorFineRightArm" : "armorRightArm";
			default -> super.getBoneNameForSegment(state, segment);
		};
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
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
			var position = segment.modelPartMatcher.apply(new Vector3f(part.x, part.y, part.z));
			snapshots.ifPresent(getBoneNameForSegment(state, segment), snapshot ->
					snapshot.setRotX(-part.xRot)
							.setRotY(-part.yRot)
							.setRotZ(part.zRot)
							.setTranslateX(position.x)
							.setTranslateY(position.y)
							.setTranslateZ(position.z)
							.skipRender(!part.visible)
							.skipChildrenRender(!part.visible));
		}
	}
}
