package org.unitego.lobecorp.util.item.weapon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.continuous.ContinuousDamages;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;
import org.unitego.lobecorp.util.entity.combat.HandAttackAttributeUtil;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.util.item.EgoCurioUtil;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentSynergyUtil;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponBurstEffect;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxEffectContext;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.component.weapon.*;
import org.unitego.lobecorp.world.item.equipment.weapon.DailyKillState;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponDamageContext;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponUseState;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;

import java.util.List;
import java.util.Optional;

public class EgoWeaponUtil {
	public static boolean attackReplacesMining(Player player) {
		for (var hand : InteractionHand.values()) {
			var stack = player.getItemInHand(hand);
			if (ItemHands.canUse(player, hand) && IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon
					&& IItemOperations.source(stack.getItem()) instanceof IItemOperations operations
					&& operations.operation(stack, ItemOperation.ATTACK, hand) != null) {
				return true;
			}
		}
		return false;
	}

	public static boolean accepts(LivingEntity owner, LivingEntity target, IEgoWeapon weapon) {
		if (owner == target || !target.isAlive() || target.level() != owner.level()
				|| target instanceof Player player && player.isCreative()) {
			return false;
		}
		if (indiscriminate(owner, weapon)
				|| target instanceof Player && weapon.component(PlayerChannelRecoveryComponent.class).isPresent()) {
			return true;
		}
		return weapon.component(TargetFilterComponent.class).orElseThrow().accepts(owner, target);
	}

	public static boolean indiscriminate(LivingEntity owner, IEgoWeapon weapon) {
		return weapon.component(LowHealthDamageComponent.class).filter(component -> component.active(owner)).isPresent();
	}

	public static int interval(LivingEntity owner, IEgoWeapon weapon) {
		EgoEquipmentSynergyUtil.tick(owner);
		return weapon.cadence().interval(owner, InteractionHand.MAIN_HAND);
	}

	public static boolean reserveAttack(LivingEntity owner, IEgoWeapon weapon, InteractionHand hand) {
		if (owner.level().isClientSide()) {
			return false;
		}
		var state = owner.getData(LcAttachmentTypes.WEAPON_USE);
		long now = owner.level().getGameTime();
		if (state.get(hand).filter(charge -> !charge.ready(now)).isPresent()) {
			return false;
		}
		var charge = new WeaponUseState.Charge(BuiltInRegistries.ITEM.getKey(weapon.asItem()), now,
				weapon.cadence().interval(owner, hand), WeaponUseState.Mode.COOLDOWN);
		owner.setData(LcAttachmentTypes.WEAPON_USE, state.with(hand, Optional.of(charge)));
		return true;
	}

	public static void fire(Player owner, IEgoWeapon weapon, InteractionHand hand) {
		WeaponSkillUtil.castEntry(owner, weapon, hand, ItemSkills.PRIMARY);
	}

	public static boolean attack(Player owner, @Nullable Entity target, IEgoWeapon weapon) {
		if (owner.level().isClientSide() || !weapon.canUse(owner)
				|| target instanceof LivingEntity living && !accepts(owner, living, weapon)) {
			return false;
		}
		return WeaponSkillUtil.castEntry(owner, weapon, InteractionHand.MAIN_HAND, ItemSkills.PRIMARY);
	}

	public static boolean performMelee(Player owner, @Nullable Entity target, IEgoWeapon weapon) {
		return performMelee(owner, target, weapon, InteractionHand.MAIN_HAND, weapon.heldStack(owner));
	}

	public static boolean performMelee(Player owner, @Nullable Entity target, IEgoWeapon weapon, InteractionHand hand, ItemStack sourceStack) {
		if (!(owner.level() instanceof ServerLevel level)) {
			return false;
		}
		if (target == null) {
			owner.resetAttackStrengthTicker();
		}
		beginCombat(owner, weapon);
		ContinuousDamages.report(owner, DamageActions.ATTACK, "", 1);
		var stack = sourceStack.copy();
		var plan = weapon.plan(owner, HandAttackAttributeUtil.damage(owner, hand), stack);
		if (target instanceof LivingEntity living) {
			strike(owner, living, weapon, plan.damage().getFirst(), plan.damage().size() > 1, plan.channels(), stack);
			if (plan.damage().size() > 1) {
				SkillVirtualEntities.add(new WeaponBurstEffect(level, owner, living, weapon, plan, stack, hand));
			}
		}
		return true;
	}

	public static List<LcDamageType> channels(LivingEntity owner, IEgoWeapon weapon) {
		return channels(owner, weapon.heldStack(owner));
	}

	public static List<LcDamageType> channels(LivingEntity owner, ItemStack stack) {
		var types = stack.get(LcDataComponents.WEAPON_DAMAGE_TYPES);
		return types == null ? List.of() : types.select(owner.getRandom());
	}

	public static void strike(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float amount,
	                          boolean bypass, List<LcDamageType> channels) {
		strike(owner, target, weapon, amount, bypass, channels, weapon.heldStack(owner).copy());
	}

	public static void strike(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float amount,
	                          boolean bypass, List<LcDamageType> channels, ItemStack sourceStack) {
		strike(owner, target, weapon, amount, bypass, channels, sourceStack, false);
	}

	public static void strike(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float amount,
	                          boolean bypass, List<LcDamageType> channels, ItemStack sourceStack, boolean alreadyDifficultyScaled) {
		if (!(owner.level() instanceof ServerLevel level) || !accepts(owner, target, weapon)) {
			return;
		}
		var plan = new WeaponAttackPlan(List.of(amount), channels);
		var template = new HitboxTemplate(new SphereSize(weapon.attackDefinition().range()), entity -> entity == target,
				context -> damageAt(owner, target, weapon, plan, bypass, sourceStack, null, context, 1, alreadyDifficultyScaled),
				weapon.attackDefinition().remote() ? HitboxPurpose.DAMAGE : HitboxPurpose.MELEE);
		var hitbox = HitboxManager.create(template, level, owner.position().add(0, owner.getBbHeight() * .5, 0), 1);
		hitbox.setSource(owner);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.ENTITY_TO_ENTITY);
		hitbox.activate();
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float amount, boolean bypass) {
		return damage(owner, target, weapon, amount, bypass, weapon.heldStack(owner));
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float amount,
	                             boolean bypass, ItemStack sourceStack) {
		return damage(owner, target, weapon, amount, bypass, channels(owner, sourceStack), sourceStack);
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                             boolean bypass, List<LcDamageType> channels) {
		return damage(owner, target, weapon, base, bypass, channels, weapon.heldStack(owner));
	}

	public static boolean damage(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                             boolean bypass, List<LcDamageType> channels, ItemStack stack) {
		return damageAt(owner, target, weapon, base, bypass, channels, stack, null);
	}

	public static boolean damageOnContact(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                                      boolean bypass, ItemStack stack, @Nullable HitboxEffectContext contact) {
		return damageOnContact(owner, target, weapon, base, bypass, channels(owner, stack), stack, contact);
	}

	public static boolean damageOnContact(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                                      boolean bypass, List<LcDamageType> channels, ItemStack stack,
	                                      @Nullable HitboxEffectContext contact) {
		return damageAt(owner, target, weapon, new WeaponAttackPlan(List.of(base), channels), bypass, stack, null,
				contact, 1, false);
	}

	/// 结算射线锁定目标的远程伤害，携带服务端接触点。
	public static boolean damageAt(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                               boolean bypass, List<LcDamageType> channels, ItemStack stack, @Nullable Vec3 contact) {
		return damageAt(owner, target, weapon, new WeaponAttackPlan(List.of(base), channels), bypass, stack, contact, null, 1, false);
	}

	public static boolean scaledDamage(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                                   double multiplier, ItemStack stack) {
		return scaledDamage(owner, target, weapon, base, multiplier, stack, null);
	}

	public static boolean scaledDamage(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float base,
	                                   double multiplier, ItemStack stack, @Nullable HitboxEffectContext contact) {
		var plan = new WeaponAttackPlan(List.of(base), channels(owner, stack));
		return damageAt(owner, target, weapon, plan, false, stack, null, contact, multiplier, false);
	}

	private static boolean damageAt(LivingEntity owner, LivingEntity target, IEgoWeapon weapon, WeaponAttackPlan plan,
	                                boolean bypass, ItemStack stack, @Nullable Vec3 contact, @Nullable HitboxEffectContext hit,
	                                double multiplier, boolean alreadyDifficultyScaled) {
		if (!(owner.level() instanceof ServerLevel level) || !accepts(owner, target, weapon)) {
			return false;
		}
		var parts = damageParts(owner, weapon, stack, plan.damage().getFirst(), plan.channels(), multiplier);
		var recovery = weapon.component(PlayerChannelRecoveryComponent.class);
		if (recovery.isPresent() && recovery.get().recover(target, plan.channels(), parts.getFirst().amount())) {
			return true;
		}
		float health = target.getHealth();
		float spirit = target.lobecorp$getRationality();
		float soul = target.lobecorp$getTheSoul();
		var equipment = new EgoWeaponDamageContext(weapon, plan, plan.damage().getFirst(), stack);
		boolean friendlyFire = indiscriminate(owner, weapon) || TargetFilterComponent.allowsFriendlyFire(weapon);
		boolean noKnockback = weapon.attackDefinition().remote() && weapon.component(NoRangedKnockbackComponent.class).isPresent();
		boolean success = MultiDamageUtil.dispatchRegistered(level, target, color -> {
			var key = color == null ? LcDamageTypes.IMPLICIT_RED_SKILL : LcDamageTypes.SKILL.key(color);
			var source = LcDamageTypes.source(level, key, owner, owner);
			source.lobecorp$setEquipmentAttack(equipment);
			source.lobecorp$add(EgoEquipmentTags.MANAGED_ATTACK);
			if (friendlyFire) {
				source.lobecorp$add(LcDamageTypeTags.CAN_HURT_ALLIES);
			}
			if (bypass) {
				source.addBypassesCooldow();
			}
			if (noKnockback) {
				source.lobecorp$disableHurtKnockback();
			}
			if (hit != null) {
				return hit.damageSource(source);
			}
			return contact == null ? source : source.lobecorp$forHitbox(contact, false);
		}, parts, alreadyDifficultyScaled);
		float actual = Math.max(0, health - target.getHealth())
				+ Math.max(0, spirit - target.lobecorp$getRationality())
				+ Math.max(0, soul - target.lobecorp$getTheSoul());
		if (success && actual > 0) {
			EgoWeaponEffectUtil.hit(owner, target, weapon, actual);
		}
		return success;
	}

	static List<MultiDamageUtil.Part> damageParts(LivingEntity owner, IEgoWeapon weapon, ItemStack stack, float base,
	                                            List<LcDamageType> channels, double multiplier) {
		float amount = (float) (modifiedDamage(owner, weapon, stack, base) * multiplier);
		return MultiDamageUtil.parts(channels, amount);
	}

	public static float modifiedDamage(LivingEntity owner, IEgoWeapon weapon, float amount) {
		return modifiedDamage(owner, weapon, weapon.heldStack(owner), amount);
	}

	public static float modifiedDamage(LivingEntity owner, IEgoWeapon weapon, ItemStack stack, float amount) {
		EgoEquipmentSynergyUtil.tick(owner);
		amount = EgoCurioUtil.weaponDamage(owner, stack, amount);
		for (var component : weapon.components(IWeaponDamageComponent.class)) {
			amount = component.modify(owner, amount);
		}
		return amount;
	}

	public static WeaponAttackPlan plan(LivingEntity owner, IEgoWeapon weapon, float damage) {
		return weapon.plan(owner, damage, weapon.heldStack(owner));
	}

	/// 仅派发本次攻击组件；不再以自行设定的超时推断“进入战斗”。
	public static void beginCombat(LivingEntity owner, IEgoWeapon weapon) {
		weapon.components(IWeaponAttackTrigger.class).forEach(component -> component.attack(owner));
	}

	public static Optional<HurtRecoveryComponent> hurtRecovery(LivingEntity owner) {
		HurtRecoveryComponent recovery = null;
		for (var hand : InteractionHand.values()) {
			if (!ItemHands.canUse(owner, hand)) {
				continue;
			}

			if (IEgoWeapon.provider(owner.getItemInHand(hand).getItem()) instanceof IEgoWeapon weapon
					&& weapon.canUse(owner, owner.getItemInHand(hand))) {
				var candidate = weapon.component(HurtRecoveryComponent.class);
				if (candidate.isPresent() && (recovery == null || candidate.get().ratio() > recovery.ratio())) {
					recovery = candidate.get();
				}
			}
		}
		return Optional.ofNullable(recovery);
	}

	public static void tick(LivingEntity owner) {
		if (owner.level().isClientSide()) {
			return;
		}
		EgoEquipmentSynergyUtil.tick(owner);
		var daily = owner.getExistingDataOrNull(LcAttachmentTypes.EGO_EQUIPMENT);
		long day = owner.level().getOverworldClockTime() / 24000;
		if (daily != null && daily.smileKills() > 0 && daily.smileDay() != day) {
			owner.setData(LcAttachmentTypes.EGO_EQUIPMENT, new DailyKillState(day, 0));
			owner.removeEffect(EgoEquipmentEffects.SMILE_REWARD);
		}
	}
}
