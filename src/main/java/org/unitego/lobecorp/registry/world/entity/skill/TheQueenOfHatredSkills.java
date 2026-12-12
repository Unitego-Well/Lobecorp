package org.unitego.lobecorp.registry.world.entity.skill;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.AttackSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.BlinkSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.CataclysmBeamSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.ConvergentSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.DamageReductionSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.DashSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.HatredChargeSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.HelixBeamSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.LaserSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.MarkSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.MonsterBiteSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.PillarOfLightSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.PurificationSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.RefractionSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.RepelSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.SlownessSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.SpinSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.StarBeamSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.StarfallSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.SweepSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.TailWhipSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.TeleportSkill;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect.QueenHelixBeamEffect;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.SkillEffectEntry;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface TheQueenOfHatredSkills {
	DeferredRegister<IEntitySkill<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.ENTITY_SKILL);
	int FAILED_SPELL_COOLDOWN = 60;
	/// 每段普通攻击的前摇时长，单位为 tick。
	int ATTACK_WINDUP_TICKS = 9;
	/// attack 和 attack2 动画均为 0.625 秒，按 20 tick/秒向上取整为 13 tick。
	int ATTACK_ANIMATION_TICKS = 13;
	/// 两段普通攻击共用一个技能，成功命中并完成后摇后切换段数。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> ATTACK = register(
			"the_queen_of_hatred_attack", "Arcana Beats", "爱意连奏",
			AttackSkill::new, properties -> properties
					.windupTicks(ATTACK_WINDUP_TICKS)
					.durationTicks(0)
					.recoveryTicks(ATTACK_ANIMATION_TICKS - ATTACK_WINDUP_TICKS)
					.cooldownTicks(0)
					.sequenceCooldown(20)
					.effects(new SkillEffectEntry("contact", SkillEffects.MELEE, 1)));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> REPEL = register(
			"the_queen_of_hatred_repel", "Evil Shall Be Punished", "邪恶退散",
			RepelSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(37)
					.durationTicks(0)
					.recoveryTicks(10)
					.cooldownTicks(0));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> SWEEP = register(
			"the_queen_of_hatred_sweep", "With Love", "满怀爱意",
			SweepSkill::new, properties -> properties
					.windupTicks(20)
					.durationTicks(0)
					.recoveryTicks(15)
					.cooldownTicks(40)
					.effects(new SkillEffectEntry("contact", SkillEffects.MELEE, 1)));

	/// 回旋前摇时长，单位为游戏刻；结束时结算近战并发射星星。
	int SPIN_WINDUP_TICKS = 15;
	/// spin 动画总长两秒，单位为游戏刻。
	int SPIN_ANIMATION_TICKS = 40;
	/// 回旋从成功开始施放时计时的冷却，单位为游戏刻。
	int SPIN_COOLDOWN_TICKS = 40;
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> SPIN = register(
			"the_queen_of_hatred_spin", "Arcana Spin", "秘法回旋",
			SpinSkill::new, properties -> properties
					.windupTicks(SPIN_WINDUP_TICKS)
					.durationTicks(0)
					.recoveryTicks(SPIN_ANIMATION_TICKS - SPIN_WINDUP_TICKS)
					.cooldownTicks(SPIN_COOLDOWN_TICKS)
					.effects(new SkillEffectEntry("contact", SkillEffects.MELEE, 1)));

	/// 星束瞄准前摇，单位为游戏刻。
	int STAR_BEAM_WINDUP_TICKS = 20;
	/// 星束发射后的收招时间，单位为游戏刻。
	int STAR_BEAM_RECOVERY_TICKS = 10;
	/// 星束从成功开始施放时计时的冷却，单位为游戏刻。
	int STAR_BEAM_COOLDOWN_TICKS = 60;
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> STAR_BEAM = register(
			"the_queen_of_hatred_star_beam", "In the Name of Justice", "以正义之名",
			StarBeamSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(STAR_BEAM_WINDUP_TICKS)
					.durationTicks(2)
					.recoveryTicks(STAR_BEAM_RECOVERY_TICKS)
					.cooldownTicks(STAR_BEAM_COOLDOWN_TICKS)
					.effects(new SkillEffectEntry("activate", SkillEffects.SNAPSHOT_DAMAGE, 1),
							new SkillEffectEntry("contact", SkillEffects.SNAPSHOT_DAMAGE, 1)));

	/// 激光发射持续 200 tick，正常完成显式重新计时 200 tick，取消或首次命中超时为 60 tick。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> LASER = register(
			"the_queen_of_hatred_laser", "In the Name of Love and Hate", "以爱与恨之名", LaserSkill::new,
			properties -> properties.locksNavigation().locksMovement()
					.windupTicks(20).durationTicks(200).recoveryTicks(10).cooldownTicks(200)
					.completionCooldown(runtime -> LaserSkill.hasContact(runtime)
							? runtime.skill().cooldownTicks() : FAILED_SPELL_COOLDOWN)
					.cancellationCooldown(FAILED_SPELL_COOLDOWN)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, .5)));
	/// 以下法术共用 20 tick 前摇和 10 tick 后摇，效果在前摇结束时生效。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> DAMAGE_REDUCTION = register(
			"the_queen_of_hatred_damage_reduction", "Magical Blessing", "魔法加护", DamageReductionSkill::new,
			properties -> spellProperties(properties).cooldownTicks(400));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> PURIFICATION = register(
			"the_queen_of_hatred_purification", "Purification of Love", "爱之净化", PurificationSkill::new,
			properties -> spellProperties(properties).cooldownTicks(400));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> SLOWNESS = register(
			"the_queen_of_hatred_slowness", "Bonds of Love", "爱之羁绊", SlownessSkill::new,
			properties -> spellProperties(properties).cooldownTicks(400));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> MARK = register(
			"the_queen_of_hatred_mark", "Sign of Villainy", "恶徒印记", MarkSkill::new,
			properties -> spellProperties(properties).cooldownTicks(400));
	/// 星陨效果独立持续 200 tick，不占用女皇后续行动。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> STARFALL = register(
			"the_queen_of_hatred_starfall", "Punishing Starfall", "惩戒星陨", StarfallSkill::new,
			properties -> spellProperties(properties).cooldownTicks(900));
	/// 光柱命中后显式开始 160 tick 冷却，落空或取消时为 60 tick。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> PILLAR_OF_LIGHT = register(
			"the_queen_of_hatred_pillar_of_light", "Light of Retribution", "天罚之光", PillarOfLightSkill::new,
			properties -> spellProperties(properties).cooldownTicks(160)
					.completionCooldown(runtime -> runtime.isSuccessful()
							? runtime.skill().cooldownTicks() : FAILED_SPELL_COOLDOWN)
					.cancellationCooldown(FAILED_SPELL_COOLDOWN)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 3)));

	/// 瞬步无前摇，位移持续 4 tick、后摇保持 6 tick。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> BLINK = register(
			"the_queen_of_hatred_blink", "Starlight Blink", "星影瞬步",
			BlinkSkill::new, TheQueenOfHatredSkills::movementProperties);

	/// 传送前后摇各 10 tick，冷却从成功开始施放时计时。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> TELEPORT = register(
			"the_queen_of_hatred_teleport", "Astral Warp", "星界跃迁",
			TeleportSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(10)
					.durationTicks(0)
					.recoveryTicks(10)
					.cooldownTicks(80));
	/// 二阶段冲刺与瞬步共用时序和冷却，每个实际移动 tick 留下一枚中型星星。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> DASH = register(
			"the_queen_of_hatred_dash", "Hysterical Starlight Blink", "星影瞬步（狂躁）",
			DashSkill::new, TheQueenOfHatredSkills::movementProperties);
	/// 折射使用小型星星，命中后的每条分支最多分裂四代。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> REFRACTION = register(
			"the_queen_of_hatred_efraction", "Starlight Refraction", "星芒折射",
			RefractionSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(15)
					.durationTicks(0)
					.recoveryTicks(10)
					.cooldownTicks(60));
	/// 聚爆持续 60 tick，均匀分布六次强吸引；冷却包含前摇、持续和后摇。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> CONVERGENT = register(
			"the_queen_of_hatred_convergent", "Love and Hate Collapse", "爱恨坍缩",
			ConvergentSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(20)
					.durationTicks(60)
					.recoveryTicks(20)
					.cooldownTicks(160)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 2)));
	/// 二阶段入场必放的 8 道绿午夜式球形旋转激光大招，不进入常规技能循环。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> HELIX_BEAM = register(
			"the_queen_of_hatred_helix_beam", "Helix of Love and Hate", "爱恨穹光",
			HelixBeamSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(QueenHelixBeamEffect.WINDUP_TICKS)
					.durationTicks(QueenHelixBeamEffect.SWEEP_TICKS)
					.recoveryTicks(15)
					.cooldownTicks(1200)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 0.6)));
	/// 三阶段怪物专属技能组：猛扑噬咬、贴地尾鞭、怨恨冲撞、终末狂束。
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> MONSTER_BITE = register(
			"the_queen_of_hatred_monster_bite", "Ravenous Bite", "猛扑噬咬",
			MonsterBiteSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(10)
					.durationTicks(4)
					.recoveryTicks(8)
					.cooldownTicks(24)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 1.8)));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> TAIL_WHIP = register(
			"the_queen_of_hatred_tail_whip", "Serpent Tail Whip", "贴地尾鞭",
			TailWhipSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(16)
					.durationTicks(0)
					.recoveryTicks(14)
					.cooldownTicks(55)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 2.2)));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> HATRED_CHARGE = register(
			"the_queen_of_hatred_hatred_charge", "Rampage of Hatred", "怨恨冲撞",
			HatredChargeSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(18)
					.durationTicks(14)
					.recoveryTicks(14)
					.cooldownTicks(90)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 2.0)));
	DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> CATACLYSM_BEAM = register(
			"the_queen_of_hatred_cataclysm_beam", "Cataclysm of Hatred", "终末狂束",
			CataclysmBeamSkill::new, properties -> properties
					.locksNavigation()
					.locksMovement()
					.windupTicks(24)
					.durationTicks(70)
					.recoveryTicks(16)
					.cooldownTicks(180)
					.effects(new SkillEffectEntry("contact", SkillEffects.ATTRIBUTE_DAMAGE, 0.9)));

	/// 瞬步与冲刺均无前摇，位移 4 tick、后摇 6 tick、冷却 40 tick。
	private static EntitySkill.Properties movementProperties(EntitySkill.Properties properties) {
		return properties.locksNavigation().locksMovement()
				.windupTicks(0).durationTicks(4).recoveryTicks(6).cooldownTicks(40);
	}

	/// 瞬时法术共用的施法时序；冷却由每个注册项配置。
	private static EntitySkill.Properties spellProperties(EntitySkill.Properties properties) {
		return properties.locksNavigation().locksMovement().windupTicks(20).durationTicks(0).recoveryTicks(10);
	}

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	private static DeferredHolder<IEntitySkill<?>, ConfiguredSkill<TheQueenOfHatred>> register(
			String name, String enUs, String zhCn,
			Function<EntitySkill.Properties, ? extends EntitySkill<TheQueenOfHatred>> factory,
			UnaryOperator<EntitySkill.Properties> properties) {
		var holder = REGISTER.register(name, id -> {
			var configuration = properties.apply(new EntitySkill.Properties()).id(id);
			return configuration.wrap(factory.apply(configuration));
		});
		LangHandler.creates(REGISTER.getNamespace(), LangHandler.translationKey("entity_skill", name), enUs, zhCn);
		return holder;
	}
}
