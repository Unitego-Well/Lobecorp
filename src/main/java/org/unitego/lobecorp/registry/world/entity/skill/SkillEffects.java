package org.unitego.lobecorp.registry.world.entity.skill;

import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.entity.skill.ISkillEffect;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.effect.EntitySkillEffects;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponSkillEffects;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellSkill;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellMotion;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellParameters;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;

import java.util.function.Supplier;

public interface SkillEffects {
	TypedDataKey<Double> BELL_ROPE_LENGTH = TypedDataKey.create();
	DeferredRegister<ISkillEffect> REGISTER = Lobecorp.register(LcRegistrieKeys.SKILL_EFFECT);
	DeferredHolder<ISkillEffect, ISkillEffect> BELL_DAMAGE = register("bell_damage", () -> (runtime, fact, amount) -> {
		if (!(runtime.skill() instanceof ConfiguredSkill<?> configured)) {
			return false;
		}
		var parameters = configured.configuration(SuspendedBellParameters.class).orElse(null);
		if (parameters == null) {
			return false;
		}
		double scale = parameters.motion() == SuspendedBellMotion.CHARGE
				? Math.clamp((double) runtime.activeTicks() / SuspendedBellSkills.FULL_CHARGE_TICKS, 0, 1) : 1;
		return SkillEffects.DAMAGE.get().apply(runtime, fact, amount * scale);
	});
	DeferredHolder<ISkillEffect, ISkillEffect> WEAPON = register("weapon", () -> WeaponSkillEffects::apply);
	DeferredHolder<ISkillEffect, ISkillEffect> ATTRIBUTE_DAMAGE =
			register("attribute_damage", () -> EntitySkillEffects::attributeDamage);
	DeferredHolder<ISkillEffect, ISkillEffect> MELEE =
			register("melee", () -> EntitySkillEffects::melee);
	DeferredHolder<ISkillEffect, ISkillEffect> SNAPSHOT_DAMAGE =
			register("snapshot_damage", () -> EntitySkillEffects::snapshotDamage);
	DeferredHolder<ISkillEffect, ISkillEffect> SWEEPER_ATTACK =
			register("sweeper_attack", () -> EntitySkillEffects::sweeperAttack);
	DeferredHolder<ISkillEffect, ISkillEffect> SWEEPER_LANDING =
			register("sweeper_landing", () -> EntitySkillEffects::sweeperLanding);
	DeferredHolder<ISkillEffect, ISkillEffect> SWEEPER_CLEANUP =
			register("sweeper_cleanup", () -> (runtime, fact, amount) -> {
				if (runtime.owner().level().isClientSide()) {
					return false;
				}
				var other = runtime.skill().definition() == SweeperSkills.SWEEP.get()
						? SweeperSkills.REASSEMBLE.get() : SweeperSkills.SWEEP.get();
				EntitySkillUtil.setCooldown(runtime.owner(), other, (int) amount);
				return true;
			});
	DeferredHolder<ISkillEffect, ISkillEffect> BELL_LINK = register("bell_link", () -> (runtime, fact, amount) -> {
		if (!(runtime.owner() instanceof Player player) || player.level().isClientSide()
				|| runtime.weaponSource() == null) {
			return false;
		}
		var hand = runtime.weaponSource().hand();
		var head = SuspendedBellHead.find(player, hand);
		switch (fact.kind()) {
			case "throw", "throw_down" -> {
				if (head == null) {
					var released = new SuspendedBellHead(player, hand, amount,
							SuspendedBellSkill.motion(runtime) == SuspendedBellMotion.GROUND_CAST);
					if (fact.kind().equals("throw_down")) {
						released.setVelocity(new Vec3(0, -1.4, 0));
					}
					VirtualEntities.add(released);
				}
			}
			case "recall" -> {
				if (head != null) {
					head.remove();
				}
			}
			case "pull" -> {
				if (head != null && head.anchored()) {
					var target = head.attachedTarget();
					if (target != null && player.onGround() && !player.isShiftKeyDown() && target.getBbWidth() < 1.5) {
						target.setDeltaMovement(player.position().subtract(target.position()).normalize().scale(1.2));
						target.hurtMarked = true;
					} else {
						player.setDeltaMovement(head.position().subtract(player.position()).normalize().scale(1.2));
						player.hurtMarked = true;
					}
				}
			}
			case "fall" -> {
				player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1).add(0, -1.2, 0));
				player.hurtMarked = true;
			}
			case "abort_fall" -> {
				var movement = player.getDeltaMovement();
				player.setDeltaMovement(movement.x, Math.max(-.2, movement.y), movement.z);
				player.hurtMarked = true;
			}
			case "swing" -> {
				if (head != null && head.anchored()) {
					var offset = player.position().subtract(head.position());
					double distance = offset.length();
					if (distance > .01) {
						var length = runtime.getData(BELL_ROPE_LENGTH);
						if (length == null) {
							length = distance;
							runtime.setData(BELL_ROPE_LENGTH, length);
						}
						if (distance >= length) {
							var outward = offset.scale(1 / distance);
							var velocity = player.getDeltaMovement();
							velocity = velocity.subtract(outward.scale(Math.max(0, velocity.dot(outward))));
							player.setDeltaMovement(velocity.subtract(outward.scale(Math.min(.3, .03 + (distance - length) * .2))));
							player.hurtMarked = true;
						}
					}
				}
			}
			case "land" -> {
				player.resetFallDistance();
				var source = runtime.weaponSource();
				var template = new HitboxTemplate(
						new SphereSize(3),
						target -> target instanceof LivingEntity living && EgoWeaponUtil.accepts(player, living, source.weapon()),
						hit -> hit.target() instanceof LivingEntity target
								&& EgoWeaponUtil.damageOnContact(player, target, source.weapon(), (float) amount, true, source.stack(), hit));
				var box = HitboxManager.create(template,
						(ServerLevel) player.level(), fact.position(), 1, runtime);
				box.setSource(player);
				box.activate();
			}
			default -> {
			}
		}
		return true;
	});
	DeferredHolder<ISkillEffect, ISkillEffect> DAMAGE = register("damage", () -> (runtime, fact, amount) -> {
		if (runtime.owner().level() instanceof ServerLevel level && fact.target() instanceof LivingEntity target) {
			var source = runtime.weaponSource();
			if (source != null) {
				return EgoWeaponUtil.damageOnContact(runtime.owner(), target, source.weapon(), (float) amount, true, source.stack(), fact.contact());
			} else {
				var owner = runtime.owner();
				var damageSource = LcDamageTypes.source(level, LcDamageTypes.IMPLICIT_RED_SKILL, owner, owner);
				return target.hurtServer(level, fact.damageSource(damageSource), (float) amount);
			}
		}
		return false;
	});
	DeferredHolder<ISkillEffect, ISkillEffect> HEAL = register("heal", () -> (runtime, fact, amount) -> {
		if (!runtime.owner().level().isClientSide()) {
			var target = fact.target() instanceof LivingEntity living ? living : runtime.owner();
			target.heal((float) amount);
			return true;
		}
		return false;
	});

	private static DeferredHolder<ISkillEffect, ISkillEffect> register(String name, Supplier<ISkillEffect> factory) {
		return REGISTER.register(name, factory);
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}
