package org.unitego.lobecorp.world.entity.damage;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;

public class CombatPanicType extends PanicType {
	private static final Identifier MOVEMENT = Lobecorp.id("panic_movement");
	private static final Identifier INCOMING = Lobecorp.id("panic_incoming_damage");
	private final Behavior behavior;

	public CombatPanicType(Behavior behavior) {
		this.behavior = behavior;
	}

	@Override
	public void onDepleted(LivingEntity entity) {
		applyModifiers(entity);
		if (preventsCombat(entity)) {
			if (entity.getUseItem().getItem() instanceof ProjectileWeaponItem) {
				entity.stopUsingItem();
			}
			if (!EntitySkillUtil.getActiveSkills(entity).isEmpty()) {
				EntitySkillUtil.require(entity).cancelAll(true);
			}
		}
	}

	@Override
	public void tick(LivingEntity entity) {
		applyModifiers(entity);
	}

	@Override
	public void onRationalityChanged(LivingEntity entity) {
		applyModifiers(entity);
	}

	@Override
	public void onRecovered(LivingEntity entity) {
		modifier(entity, Attributes.MOVEMENT_SPEED, MOVEMENT, 0);
		modifier(entity, LcAttributes.DAMAGE_TAKEN_MULTIPLIER, INCOMING, 0);
	}

	@Override
	public boolean preventsCombat(LivingEntity entity) {
		return behavior == Behavior.PANIC && ResourceBreakUtil.state(entity).panicBroken();
	}

	@Override
	public float outgoingMultiplier(LivingEntity entity) {
		var resources = entity.getExistingDataOrNull(LcAttachmentTypes.LC_RESOURCES);
		if (resources == null || resources.rationality() >= 0) {
			return 1.0F;
		}

		boolean panic = ResourceBreakUtil.state(entity).panicBroken();
		return switch (behavior) {
			case ATROPHIED -> panic ? 0.6F : 0.8F;
			case AGITATED -> panic ? 1.3F : 1.15F;
			case PANIC -> 1.0F;
		};
	}

	private void applyModifiers(LivingEntity entity) {
		var resources = entity.getExistingDataOrNull(LcAttachmentTypes.LC_RESOURCES);
		boolean low = resources != null && resources.rationality() < 0;
		boolean panic = low && ResourceBreakUtil.state(entity).panicBroken();
		double movement = panic && behavior == Behavior.PANIC ? -0.5 : 0;
		double incoming = low && behavior == Behavior.AGITATED ? panic ? 0.5 : 0.15 : 0;
		modifier(entity, Attributes.MOVEMENT_SPEED, MOVEMENT, movement);
		modifier(entity, LcAttributes.DAMAGE_TAKEN_MULTIPLIER, INCOMING, incoming);
	}

	private static void modifier(LivingEntity entity, Holder<Attribute> attribute, Identifier id, double amount) {
		var instance = entity.getAttribute(attribute);
		if (instance == null) {
			return;
		}

		var previous = instance.getModifier(id);
		if (amount == 0) {
			if (previous != null) {
				instance.removeModifier(id);
			}
		} else if (previous == null || previous.amount() != amount) {
			instance.removeModifier(id);
			instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	public enum Behavior {
		PANIC, ATROPHIED, AGITATED
	}
}
