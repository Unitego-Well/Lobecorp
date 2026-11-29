package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredAnim;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatredCallouts.CalloutEvent;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect.QueenHelixBeamEffect;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;

/// 爱恨穹光：憎恶皇后二阶段入场必放的 8 道绿午夜式球形旋转激光大招。
public class HelixBeamSkill extends EntitySkill<TheQueenOfHatred> {
	public HelixBeamSkill(Properties properties) {
		super(properties);
	}

	@Override
	public void onWindupStart(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.setHovering(true);
		queen.playActionAnimation(TheQueenOfHatredAnim.SPELL);
		queen.lockSkillFacing();
		if (queen.level() instanceof ServerLevel level) {
			SkillVirtualEntities.add(new QueenHelixBeamEffect(level, queen.getBoundingBox().getCenter(), queen, runtime));
		}
	}

	@Override
	public void onWindupTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.restoreSkillFacing();
	}

	@Override
	public void onActivate(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		var target = queen.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
		queen.emitCallout(CalloutEvent.PHASE_TWO_SWEEP_BURST, target, true);
	}

	@Override
	public void onTick(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.restoreSkillFacing();
	}

	@Override
	public void onEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.stopActionAnimation();
	}

	@Override
	public void onRecoveryEnd(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.stopActionAnimation();
		queen.setHovering(false);
	}

	@Override
	public void onCancel(TheQueenOfHatred queen, EntitySkillRuntime<TheQueenOfHatred> runtime) {
		queen.stopActionAnimation();
		queen.setHovering(false);
	}
}
