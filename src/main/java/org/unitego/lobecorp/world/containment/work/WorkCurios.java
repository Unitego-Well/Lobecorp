package org.unitego.lobecorp.world.containment.work;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.ToolBehavior;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;
import org.unitego.lobecorp.world.item.component.curio.IWorkEffect;

public class WorkCurios {
	private static final double RESEARCH_NOTES_BONUS = 10;

	public static double success(LivingEntity worker, WorkType type, ResourceKey<AbnormalityDefinition> species) {
		double points = researchNotesBonus(worker);
		for (var component : EgoCurioUtil.components(worker)) {
			if (component instanceof IWorkEffect effect) {
				points += effect.success(worker, type, species);
			}
		}

		return points;
	}

	public static double speed(LivingEntity worker) {
		double points = researchNotesBonus(worker);
		for (var component : EgoCurioUtil.components(worker)) {
			if (component instanceof IWorkEffect effect) {
				points += effect.speed(worker);
			}
		}
		return points;
	}

	private static double researchNotesBonus(LivingEntity worker) {
		return EntityStateTags.has(worker, ToolBehavior.RESEARCH_NOTES_TAG) ? RESEARCH_NOTES_BONUS : 0;
	}

}
