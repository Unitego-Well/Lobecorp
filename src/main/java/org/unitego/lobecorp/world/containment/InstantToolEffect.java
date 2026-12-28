package org.unitego.lobecorp.world.containment;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.stream.StreamSupport;

final class InstantToolEffect {
	static final int EFFECT_DURATION = 1200;
	static final int CLOCK_INTERVAL = 200;
	static final int MAX_CLOCK_CHARGE = 3;
	private static final int MAX_REINFORCEMENT = 3;

	private InstantToolEffect() {}

	static @Nullable Plan prepare(ToolBehavior.Effect effect, ServerPlayer player, FacilitySavedData ledger,
	                              UUID facility, SpecimenBehaviorState current, long now) {
		if (now < current.cooldownUntil()) {
			return null;
		}
		return switch (effect) {
			case NONE -> new Plan(current.charge(), 0, false, () -> {});
			case MIRROR_OF_ADJUSTMENT -> new Plan(current.charge(), deadline(now, EFFECT_DURATION), false, () -> rotateVirtues(player));
			case SKIN_PROPHECY -> prepareSkinProphecy(player, current);
			case PORTRAIT_OF_ANOTHER_WORLD -> preparePortrait(player, ledger, facility, now);
			case OLD_FAITH_AND_PROMISE -> prepareReinforcement(player);
			case BACKWARD_CLOCK -> prepareClock(ledger, facility, current, now);
			default -> throw new IllegalArgumentException("Not an instant tool effect: " + effect);
		};
	}

	private static @Nullable Plan prepareSkinProphecy(ServerPlayer player, SpecimenBehaviorState current) {
		var existing = player.getEffect(LcMobEffects.SKIN_PROPHECY);
		var next = new MobEffectInstance(LcMobEffects.SKIN_PROPHECY, EFFECT_DURATION);
		if (!player.canBeAffected(next) || existing != null
				&& (existing.getAmplifier() > 0 || existing.isInfiniteDuration() || existing.getDuration() >= EFFECT_DURATION)) {
			return null;
		}
		return new Plan(current.charge(), 0, false, () -> player.addEffect(next), () -> {});
	}

	static long deadline(long now, long duration) {
		return now + Math.min(duration, Long.MAX_VALUE - now);
	}

	static void rotateVirtues(ServerPlayer player) {
		var types = VirtueType.values();
		var points = new double[types.length];
		for (int index = 0; index < types.length; index++) {
			points[index] = Virtues.basePoints(player, types[index]);
		}
		for (int index = 0; index < types.length; index++) {
			Virtues.setPoints(player, types[(index + 1) % types.length], points[index]);
		}
	}

	private static @Nullable Plan preparePortrait(ServerPlayer player, FacilitySavedData ledger, UUID facility, long now) {
		var site = ledger.facility(facility).orElse(null);
		if (site == null) {
			return null;
		}
		var level = player.level();
		var employee = StreamSupport.stream(level.getAllEntities().spliterator(), false)
				.filter(FacilityEmployee.class::isInstance).map(FacilityEmployee.class::cast)
				.filter(candidate -> candidate.isAlive() && level.isLoaded(candidate.blockPosition())
						&& candidate.serves(facility, site.supervisor()))
				.min(Comparator.comparingDouble((FacilityEmployee candidate) -> player.distanceToSqr(candidate))
						.thenComparing(FacilityEmployee::getUUID)).orElse(null);
		if (employee == null) {
			return null;
		}
		var bond = new PortraitBond(employee.getUUID(), facility, deadline(now, EFFECT_DURATION));
		return new Plan(0, 0, false, () -> player.setData(LcAttachmentTypes.PORTRAIT_BOND, Optional.of(bond)));
	}

	private static @Nullable Plan prepareReinforcement(ServerPlayer player) {
		var stack = player.getMainHandItem();
		if (!(IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon)) {
			return null;
		}
		int level = stack.getOrDefault(LcDataComponents.EGO_REINFORCEMENT.get(), 0);
		if (level >= MAX_REINFORCEMENT) {
			return null;
		}
		int next = rollReinforcement(level, player.getRandom()::nextDouble);
		return new Plan(0, 0, false, () -> applyReinforcement(stack, next));
	}

	static int rollReinforcement(int level, DoubleSupplier random) {
		double chance = switch (level) {
			case 0 -> 0.8;
			case 1 -> 0.65;
			case 2 -> 0.5;
			default -> throw new IllegalArgumentException("Cannot reinforce level " + level);
		};
		return random.getAsDouble() < chance ? level + 1 : Math.max(0, level - 1);
	}

	static void applyReinforcement(ItemStack stack, int level) {
		var id = Lobecorp.id("equipment.ego_reinforcement");
		var current = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		var modifiers = new ItemAttributeModifiers(current.modifiers().stream()
				.filter(entry -> !entry.matches(LcAttributes.ATTACK_DAMAGE_MAIN_HAND, id)).toList());
		if (level == 0) {
			stack.remove(LcDataComponents.EGO_REINFORCEMENT.get());
		} else {
			stack.set(LcDataComponents.EGO_REINFORCEMENT.get(), level);
			modifiers = modifiers.withModifierAdded(LcAttributes.ATTACK_DAMAGE_MAIN_HAND,
					new AttributeModifier(id, level, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		}
		if (!current.equals(modifiers)) {
			stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
		}
	}

	private static @Nullable Plan prepareClock(FacilitySavedData ledger, UUID facility, SpecimenBehaviorState current, long now) {
		if (current.charge() < MAX_CLOCK_CHARGE) {
			return new Plan(current.charge() + 1, deadline(now, CLOCK_INTERVAL), false, () -> {});
		}
		return ledger.hasActiveMeltdowns(facility, now) ? new Plan(0, 0, true, () -> {}) : null;
	}

	static final class Plan {
		final int charge;
		final long cooldownUntil;
		final boolean rewindsMeltdowns;
		final BooleanSupplier beforeCommit;
		final Runnable apply;

		private Plan(int charge, long cooldownUntil, boolean rewindsMeltdowns, Runnable apply) {
			this(charge, cooldownUntil, rewindsMeltdowns, () -> true, apply);
		}

		private Plan(int charge, long cooldownUntil, boolean rewindsMeltdowns, BooleanSupplier beforeCommit, Runnable apply) {
			this.charge = charge;
			this.cooldownUntil = cooldownUntil;
			this.rewindsMeltdowns = rewindsMeltdowns;
			this.beforeCommit = beforeCommit;
			this.apply = apply;
		}
	}
}
