package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.WorkType;

public interface IWorkEffect extends ICurioComponent {
	double success(LivingEntity worker, WorkType type, ResourceKey<AbnormalityDefinition> species);

	double speed(LivingEntity worker);
}
