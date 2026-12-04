package org.unitego.lobecorp.world.containment.work;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.ToolBehavior;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.entity.state.EntityStateTags;

public class WorkCurios {
	private static final ResourceKey<AbnormalityDefinition> ONE_SIN =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id("one_sin_and_hundreds_of_good_deeds"));
	private static final ResourceKey<AbnormalityDefinition> HAPPY_TEDDY_BEAR =
			ResourceKey.create(LcRegistrieKeys.ABNORMALITY, Lobecorp.id("happy_teddy_bear"));
	private static final double SANGUINE_DESIRE_PENALTY = -10;
	private static final double RESEARCH_NOTES_BONUS = 10;

	public static double success(LivingEntity worker, WorkType type, ResourceKey<AbnormalityDefinition> species) {
		double points = researchNotesBonus(worker);
		for (var stack : EgoCurioUtil.equipped(worker)) {
			if (stack.is(EgoCuriosItems.PENITENCE.get()) && species.equals(ONE_SIN)) {
				points += 10;
			} else if (stack.is(EgoCuriosItems.BEAR_PAWS.get()) && species.equals(HAPPY_TEDDY_BEAR)) {
				points += 10;
			} else if (stack.is(EgoCuriosItems.GRINDER_MK4.get()) && type == WorkType.INSIGHT) {
				points += 3;
			} else if (stack.is(EgoCuriosItems.JUSTITIA.get()) && type == WorkType.REPRESSION
					|| stack.is(EgoCuriosItems.GOLD_RUSH.get()) && type == WorkType.INSTINCT) {
				points += 6;
			} else if (stack.is(EgoCuriosItems.SANGUINE_DESIRE.get()) && holdsSanguineDesire(worker)) {
				points += SANGUINE_DESIRE_PENALTY;
			}
		}

		return points;
	}

	public static double speed(LivingEntity worker) {
		double notes = researchNotesBonus(worker);
		if (!holdsSanguineDesire(worker)) {
			return notes;
		}

		return notes + EgoCurioUtil.equipped(worker).stream()
				.filter(stack -> stack.is(EgoCuriosItems.SANGUINE_DESIRE.get())).count() * SANGUINE_DESIRE_PENALTY;
	}

	private static double researchNotesBonus(LivingEntity worker) {
		return EntityStateTags.has(worker, ToolBehavior.RESEARCH_NOTES_TAG) ? RESEARCH_NOTES_BONUS : 0;
	}

	private static boolean holdsSanguineDesire(LivingEntity worker) {
		return worker.getMainHandItem().is(EgoWeaponItems.SANGUINE_DESIRE.get());
	}
}
