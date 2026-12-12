package org.unitego.lobecorp.world.item.equipment.weapon;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.*;

public class EgoWeaponDamageContext {
	private final IEgoWeapon weapon;
	private final WeaponAttackPlan plan;
	private final float original;
	private final ItemStack stack;
	private final Set<UUID> handled = new HashSet<>();
	private final Map<UUID, Float> healthBefore = new HashMap<>();

	public EgoWeaponDamageContext(IEgoWeapon weapon, WeaponAttackPlan plan, float original, ItemStack stack) {
		this.weapon = weapon;
		this.plan = plan;
		this.original = original;
		this.stack = stack.copy();
	}

	public ItemStack stack() {
		return stack;
	}

	public IEgoWeapon weapon() {
		return weapon;
	}

	public WeaponAttackPlan plan() {
		return plan;
	}

	public float scale() {
		return original > 0 ? plan.damage().getFirst() / original : 1;
	}

	public void capture(LivingEntity target) {
		healthBefore.put(target.getUUID(), target.getHealth());
	}

	public float actualHealthDamage(LivingEntity target, float amount) {
		return Math.min(amount, healthBefore.getOrDefault(target.getUUID(), amount));
	}

	public boolean firstHit(LivingEntity target) {
		return handled.add(target.getUUID());
	}
}
