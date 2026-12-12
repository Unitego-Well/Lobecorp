package org.unitego.lobecorp.world.item.equipment.weapon.attack;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponShot;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.function.Supplier;

public class RangedAttackDefinition extends WeaponAttackDefinition {
	private final IWeaponShot shot;
	private final boolean aim;
	private final Supplier<? extends SoundEvent> sound;

	public RangedAttackDefinition(double range, IWeaponShot shot, HandPolicy hands, boolean aim) {
		this(range, shot, hands, aim, () -> SoundEvents.CROSSBOW_SHOOT);
	}

	public RangedAttackDefinition(double range, IWeaponShot shot, HandPolicy hands, boolean aim,
	                              Supplier<? extends SoundEvent> sound) {
		super(range, hands);
		this.shot = shot;
		this.aim = aim;
		this.sound = sound;
	}

	public IWeaponShot shot() {
		return shot;
	}

	public void shoot(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                  ItemStack source, float damage) {
		var stack = source.copy();
		var plan = weapon.plan(owner, damage, stack);
		shot.shootFrom(level, owner, weapon, hand, stack, plan);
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

}
