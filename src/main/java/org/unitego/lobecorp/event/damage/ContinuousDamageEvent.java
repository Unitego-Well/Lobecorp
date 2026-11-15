package org.unitego.lobecorp.event.damage;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageTypeStack;

/// 事件只读描述本次变化；订阅者可通过公共API覆盖或移除实例，运行器不会写回过期实例。
public class ContinuousDamageEvent extends LivingEvent {
	private final Identifier key;
	private final DamageTypeStack stack;
	private final Stage stage;
	private final int units;
	private final boolean actualDamage;

	public ContinuousDamageEvent(LivingEntity entity, Identifier key, DamageTypeStack stack, Stage stage, int units, boolean actualDamage) {
		super(entity);
		this.key = key;
		this.stack = stack;
		this.stage = stage;
		this.units = units;
		this.actualDamage = actualDamage;
	}

	public Identifier key() {
		return key;
	}

	public DamageTypeStack stack() {
		return stack;
	}

	public Stage stage() {
		return stage;
	}

	public int units() {
		return units;
	}

	public boolean actualDamage() {
		return actualDamage;
	}

	public enum Stage {
		APPLIED, TRIGGERED, REMOVED
	}
}
