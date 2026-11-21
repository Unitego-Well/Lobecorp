package org.unitego.lobecorp.world.item.equipment.weapon.attack;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponShot;

import java.util.function.Supplier;

public class RangedAttackDefinition extends WeaponAttackDefinition {
	private final IWeaponShot shot;
	private final HandPolicy hands;
	private final boolean aim;
	private final Supplier<? extends SoundEvent> sound;

	public RangedAttackDefinition(double range, IWeaponShot shot, HandPolicy hands, boolean aim) {
		this(range, shot, hands, aim, () -> SoundEvents.CROSSBOW_SHOOT);
	}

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

	@Override
	public boolean allows(InteractionHand hand) {
		return super.allows(hand) || hands == HandPolicy.BOTH;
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
