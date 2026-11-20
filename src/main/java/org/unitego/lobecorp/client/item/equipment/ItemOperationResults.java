package org.unitego.lobecorp.client.item.equipment;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.network.tc.ItemOperationResultPayload;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.MultiStageSkill;

public interface ItemOperationResults {
	static void accept(IPayloadContext context, ItemOperationResultPayload payload) {
		var player = context.player();
		var result = payload.result();
		if (result == ItemOperationResultPayload.Result.REJECTED
				|| result == ItemOperationResultPayload.Result.INVALIDATED
				|| result == ItemOperationResultPayload.Result.WAITING) {
			var data = EntitySkillUtil.activeRuntimeData(player);
			var rejected = data.predictions.remove(payload.inputId());
			if (rejected != null && rejected.skill().logic()
					instanceof MultiStageSkill<?> sequence) {
				data.multiStageSequences.remove(sequence);
			}
			for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
				if (runtime.inputId() == payload.inputId() && runtime.id() < 0) {
					EntitySkillUtil.cancelRuntime(player, runtime, true);
				}
			}
		}
	}
}
