package org.unitego.lobecorp.world.item.equipment.attack;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import org.unitego.lobecorp.world.item.component.equipment.IWeaponShot;

import java.util.function.Supplier;

public class RangedAttackDefinition extends WeaponAttackDefinition {
	private final IWeaponShot shot;
	private final HandPolicy hands;
	private final boolean aim;
	private final Supplier<? extends SoundEvent> sound;

	public RangedAttackDefinition(double range, IWeaponShot shot, HandPolicy hands, boolean aim,
	                              Supplier<? extends SoundEvent> sound) {
		super(range);
		this.shot = shot;
		this.hands = hands;
		this.aim = aim;
		this.sound = sound;
	}

	public IWeaponShot shot() {
		return shot;
	}

	public boolean allows(InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND || hands == HandPolicy.BOTH;
	}

	public boolean aiming() {
		return aim;
	}

	public Supplier<? extends SoundEvent> sound() {
		return sound;
	}

	@Override
	public boolean remote() {
		return true;
	}

	public enum HandPolicy {
		MAIN_HAND, BOTH
	}
}
