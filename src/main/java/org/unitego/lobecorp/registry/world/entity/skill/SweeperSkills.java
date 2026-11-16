package org.unitego.lobecorp.registry.world.entity.skill;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.ordeal.indigo.skill.AttackSkill;
import org.unitego.lobecorp.world.entity.ordeal.indigo.skill.LeapSkill;
import org.unitego.lobecorp.world.entity.ordeal.indigo.skill.ReassembleSkill;
import org.unitego.lobecorp.world.entity.ordeal.indigo.skill.SweepSkill;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;

/// 清道夫
public interface SweeperSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	/// 清理结束动画及淡出期间保持技能占用的后摇 tick。
	int CLEANUP_RECOVERY_TICKS = 15;

	/// 普通攻击
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Sweeper>> ATTACK = register(
			"sweeper_attack", "Normal Attack", "普通攻击",
			AttackSkill::new, p -> p
					.locksNavigation()
					.locksMovement()
					.windupTicks(6)
					.durationTicks(0)
					.recoveryTicks(14)
					.cooldownTicks(0)
					.sequenceCooldown(20)
					.effects(new SkillEffectEntry("contact", SkillEffects.SWEEPER_ATTACK, 1.5)));
	/// 飞扑
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Sweeper>> LEAP = register(
			"sweeper_leap", "Leap", "飞扑",
			LeapSkill::new, p -> p
					.locksNavigation()
					.windupTicks(5)
					.durationTicks(-1)
					.recoveryTicks(10)
					.cooldownTicks(5 * 20)
					.effects(new SkillEffectEntry("flight_contact", SkillEffects.ATTRIBUTE_DAMAGE, .15),
							new SkillEffectEntry("landing_contact", SkillEffects.SWEEPER_LANDING, 1)));
	/// 清扫
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Sweeper>> SWEEP = register(
			"sweeper_sweep", "Sweep", "清扫",
			SweepSkill::new, p -> p
					.locksNavigation()
					.locksMovement()
					.windupTicks(17)
					.durationTicks(-1)
					.recoveryTicks(CLEANUP_RECOVERY_TICKS)
					.cooldownTicks(10)
					.cancellationCooldown(CLEANUP_RECOVERY_TICKS)
					.effects(new SkillEffectEntry("cancelled", SkillEffects.SWEEPER_CLEANUP, CLEANUP_RECOVERY_TICKS)));
	/// 重组
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Sweeper>> REASSEMBLE = register(
			"sweeper_reassemble", "Reassemble", "重组",
			ReassembleSkill::new, p -> p
					.locksNavigation()
					.locksMovement()
					.windupTicks(17)
					.durationTicks(-1)
					.recoveryTicks(CLEANUP_RECOVERY_TICKS)
					.cooldownTicks(10)
					.cancellationCooldown(CLEANUP_RECOVERY_TICKS)
					.effects(new SkillEffectEntry("cancelled", SkillEffects.SWEEPER_CLEANUP, CLEANUP_RECOVERY_TICKS)));

	/// 清扫进行声为原每12刻的2.2倍：每60刻11次，用整数累计保持5/6刻节奏。
	static boolean cleanupSoundTick(int activeTick) {
		return activeTick > 0 && (long) activeTick * 11 / 60 != (long) (activeTick - 1) * 11 / 60;
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<Sweeper>> register(
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<Sweeper>> factory,
			UnaryOperator<EntitySkill.Properties> properties) {
		var holder = REGISTER.register(name, id -> {
			var configuration = properties.apply(new EntitySkill.Properties()).id(id);
			return configuration.wrap(factory.apply(configuration));
		});
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), enUs, zhCn);
		return holder;
	}

}
