package org.unitego.lobecorp.client.item.curio;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.unitego.lobecorp.registry.client.animation.LcDataTickets;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;

public class ComprehensionBackCurioRenderer extends GeoCurioRenderer {
	public ComprehensionBackCurioRenderer() {
		super("comprehension_back");
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		String slot = pass.renderState().getGeckolibData(LcDataTickets.CURIO_SLOT);
		// 原模型左右骨骼命名反向；每件背饰只显示所在一侧。
		String hiddenSide = EgoCurioSlots.identifier(EgoCurioSlots.LEFT_BACK).equals(slot) ? "left" : "right";
		for (String height : new String[]{"upper", "middle", "lower"}) {
			snapshots.get(hiddenSide + "_" + height + "_tentacle_root").ifPresent(snapshot ->
					snapshot.setScaleX(0).setScaleY(0).setScaleZ(0));
		}
	}
}
