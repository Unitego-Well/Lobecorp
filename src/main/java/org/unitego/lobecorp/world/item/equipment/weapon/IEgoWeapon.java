package org.unitego.lobecorp.world.item.equipment.weapon;

import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.item.IEquipmentSkillProvider;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.component.weapon.AttackCadenceComponent;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponComponent;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponPattern;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.SkillAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.WeaponAttackDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public interface IEgoWeapon extends IEquipmentSkillProvider {
	static IEgoWeapon require(Item item) {
		if (provider(item) instanceof IEgoWeapon weapon) {
			return weapon;
		}
		throw new IllegalArgumentException("No integrated weapon definition for " + BuiltInRegistries.ITEM.getKey(item));
	}

	static IEquipmentSkillProvider provider(Item item) {
		return item instanceof IEquipmentSkillProvider provider ? provider : EgoWeaponItems.BINDINGS.get(item);
	}


	@Override
	default void collectSkills(LivingEntity owner, InteractionHand hand, ItemStack stack, Consumer<IEntitySkill<?>> collector) {
		if (canUse(owner, stack)) {
			var itemId = BuiltInRegistries.ITEM.getKey(asItem());
			stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY).entries()
					.forEach(entry -> entry.resolve(itemId).ifPresent(collector));
		}
	}
	EgoWeaponDefinition equipment();

	default Item asItem() {
		return (Item) this;
	}

	default <T extends IWeaponComponent> Optional<T> component(Class<T> type) {
		return equipment().components().stream().filter(type::isInstance).map(type::cast).findFirst();
	}

	default <T extends IWeaponComponent> List<T> components(Class<T> type) {
		return equipment().components().stream().filter(type::isInstance).map(type::cast).toList();
	}

	default WeaponAttackDefinition attackDefinition() {
		return equipment().attack();
	}

	default AttackCadenceComponent cadence() {
		return component(AttackCadenceComponent.class).orElseThrow();
	}

	default IEntitySkill<Player> attackSkill() {
		return equipment().attack() instanceof SkillAttackDefinition custom
				? custom.normal() : equipment().attackSkill().get();
	}

	default List<IEntitySkill<Player>> extraSkills() {
		var result = new ArrayList<IEntitySkill<Player>>();
		equipment().triggeredSkills().values().forEach(binding -> result.add(binding.skill().get()));
		if (equipment().attack() instanceof SkillAttackDefinition custom) {
			result.add(custom.special());
		}
		if (equipment().attack() instanceof RangedAttackDefinition ranged
				&& ranged.aiming()) {
			result.add(equipment().aimSkill().get());
		}
		return List.copyOf(result);
	}

	default ItemStack heldStack(LivingEntity owner) {
		if (owner.getMainHandItem().getItem() == this) {
			return owner.getMainHandItem();
		}
		if (owner.getOffhandItem().getItem() == this) {
			return owner.getOffhandItem();
		}
		return asItem().getDefaultInstance();
	}

	default boolean canUse(LivingEntity owner, ItemStack stack) {
		var requirements = stack.get(LcDataComponents.VIRTUE_REQUIREMENTS);
		return requirements != null && requirements.canUse(owner) && stack.has(LcDataComponents.WEAPON_DAMAGE_TYPES);
	}

	default boolean canUse(LivingEntity owner) {
		return canUse(owner, heldStack(owner));
	}

	default WeaponAttackPlan plan(LivingEntity owner, float damage, ItemStack stack) {
		var types = stack.get(LcDataComponents.WEAPON_DAMAGE_TYPES);
		var channels = types == null ? List.<LcDamageType>of() : types.select(owner.getRandom());
		return component(IWeaponPattern.class).orElseThrow().plan(owner, damage, channels);
	}
}
