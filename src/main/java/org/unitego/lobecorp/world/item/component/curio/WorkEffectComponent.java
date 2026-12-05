package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;

public final class WorkEffectComponent implements IWorkEffect {
	private final @Nullable WorkType workType;
	private final @Nullable ResourceKey<AbnormalityDefinition> species;
	private final @Nullable CurioEquipmentCondition equipment;
	private final double success;
	private final double speed;

	private WorkEffectComponent(@Nullable WorkType workType, @Nullable ResourceKey<AbnormalityDefinition> species,
	                            @Nullable CurioEquipmentCondition equipment, double success, double speed) {
		this.workType = workType;
		this.species = species;
		this.equipment = equipment;
		this.success = success;
		this.speed = speed;
	}

	public static WorkEffectComponent forSpecies(ResourceKey<AbnormalityDefinition> species, double success) {
		return new WorkEffectComponent(null, species, null, success, 0);
	}

	public static WorkEffectComponent forWorkType(WorkType type, double success) {
		return new WorkEffectComponent(type, null, null, success, 0);
	}

	public static WorkEffectComponent forEquipment(CurioEquipmentCondition equipment, double success, double speed) {
		return new WorkEffectComponent(null, null, equipment, success, speed);
	}

	@Override
	public double success(LivingEntity worker, WorkType type, ResourceKey<AbnormalityDefinition> species) {
		return (workType == null || workType == type) && (this.species == null || this.species.equals(species))
				&& matchesEquipment(worker) ? success : 0;
	}

	@Override
	public double speed(LivingEntity worker) {
		return matchesEquipment(worker) ? speed : 0;
	}

	private boolean matchesEquipment(LivingEntity worker) {
		return equipment == null || equipment.matches(worker, worker.getMainHandItem());
	}
}
