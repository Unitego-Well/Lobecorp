package org.unitego.lobecorp.client.item.curio;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.BoneSnapshots;
import net.minecraft.client.Minecraft;
import org.unitego.lobecorp.client.animation.LcAnimationBoneAdapter;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;
import top.theillusivec4.curios.api.SlotContext;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;

public class ComprehensionBackCurioRenderer extends GeoCurioRenderer {
	public ComprehensionBackCurioRenderer() {
		super("comprehension_back");
	}

	@Override
	protected void addCurioRenderData(SlotContext context, HumanoidRenderState state) {
		var back = ComprehensionBack.find(context);
		var model = back == null ? null : back.modelEntity();
		if (model != null && model.animation() != null) {
			state.addGeckolibData(LcDataTickets.CURIO_ANIMATION, model.animation());
		}
		state.addGeckolibData(DataTickets.PARTIAL_TICK,
				Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		var animation = pass.renderState().getGeckolibData(LcDataTickets.CURIO_ANIMATION);
		if (animation != null) {
			float partialTick = pass.renderState().getPartialTick();
			var pose = LcClientAnimations.visualPose(animation, partialTick);
			if (pose != null) {
				LcAnimationBoneAdapter.apply(pose, snapshots);
			}
		}
		String slot = pass.renderState().getGeckolibData(LcDataTickets.CURIO_SLOT);
		// 原模型左右骨骼命名反向；每件背饰只显示所在一侧。
		String hiddenSide = EgoCurioSlots.identifier(EgoCurioSlots.LEFT_BACK).equals(slot) ? "left" : "right";
		for (String height : new String[]{"upper", "middle", "lower"}) {
			snapshots.get(hiddenSide + "_" + height + "_tentacle_root").ifPresent(snapshot ->
					snapshot.setScaleX(0).setScaleY(0).setScaleZ(0));
		}
	}
}
