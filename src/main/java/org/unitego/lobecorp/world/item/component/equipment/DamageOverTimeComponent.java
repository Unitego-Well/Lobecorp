package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.registry.world.damage.ContinuousDamageTypes;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageSourceSpec;
import org.unitego.lobecorp.world.entity.damage.continuous.TriggerBudget;

import java.util.List;
import java.util.Optional;

public record DamageOverTimeComponent(Identifier id, LcDamageType channel, float amount, int interval,
                                      int duration) implements IWeaponHitComponent {
	@Override
	public void hit(LivingEntity owner, LivingEntity target, float actual) {
		var source = new DamageSourceSpec(DamageTypes.GENERIC, List.of(channel), Optional.of(owner.getUUID()), true);
		var stack = ContinuousDamages.builder(ContinuousDamageTypes.PERIODIC, source)
				.damage(amount)
				.interval(interval)
				.duration(duration)
				.charges(duration / interval, TriggerBudget.Consumption.ATTEMPT)
				.build();
		ContinuousDamages.apply(target, id, stack);
	}
}
