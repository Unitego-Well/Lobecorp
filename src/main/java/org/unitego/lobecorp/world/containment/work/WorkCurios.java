package org.unitego.lobecorp.world.containment.work;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.egocurios.GiftEffects;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.ToolBehavior;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;

import java.util.Locale;

public class WorkCurios {
	private static final double RESEARCH_NOTES_BONUS = 10;

	public static double success(LivingEntity worker, WorkType type, ResourceKey<AbnormalityDefinition> species) {
		var workType = Identifier.fromNamespaceAndPath("containment", type.name().toLowerCase(Locale.ROOT));
		return researchNotesBonus(worker) + GiftEffects.workSuccess(worker, species.identifier(), workType);
	}

	public static double speed(LivingEntity worker) {
		return researchNotesBonus(worker) + GiftEffects.workSpeed(worker);
	}

	private static double researchNotesBonus(LivingEntity worker) {
		return EntityStateTags.has(worker, ToolBehavior.RESEARCH_NOTES_TAG) ? RESEARCH_NOTES_BONUS : 0;
	}

}
