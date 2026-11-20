package org.unitego.lobecorp.world.entity.bench;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.ResourceBreaks;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.SoulTypes;
import org.unitego.lobecorp.util.entity.EntityUtil;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.world.entity.damage.LcShieldState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SoulRecoveryChecks {
	private static final ChunkPos TEST_CHUNK = new ChunkPos(0, 0);
	private static final int HIT_TICK = 20;
	private static final int RECOVERY_DELAY = 200;
	private static final int BOSS_DEPLETION_DELAY = 600;
	private static final int DEPLETION_DELAY = 1200;
	private static final float EPSILON = 0.0001F;
	private final List<Mob> targets = new ArrayList<>();
	private Mob ordinary;
	private Mob boss;
	private Mob healthTarget;
	private Mob spiritTarget;
	private Mob soulTarget;
	private Mob shielded;
	private Mob bossUnderFire;
	private long startTick;
	private boolean forced;
	private int checks;
	private float bossRationalityAfterHit;
	private float bossSoulAfterHit;

	public void setup(ServerLevel level) {
		forced = level.getChunkSource().updateChunkForced(TEST_CHUNK, true);
		level.getChunk(TEST_CHUNK.x(), TEST_CHUNK.z());
	}

	public boolean ready(ServerLevel level) {
		return level.areEntitiesActuallyLoadedAndTicking(TEST_CHUNK);
	}

	public int checks() {
		return checks;
	}

	public void start(ServerLevel level) {
		startTick = level.getGameTime();
		ordinary = spawn(level, EntityType.PIG);
		boss = spawn(level, EntityType.WITHER);
		healthTarget = spawn(level, EntityType.PIG);
		spiritTarget = spawn(level, EntityType.PIG);
		soulTarget = spawn(level, EntityType.PIG);
		shielded = spawn(level, EntityType.PIG);
		bossUnderFire = spawn(level, EntityType.WITHER);
		require(!EntityUtil.isBoss(ordinary) && EntityUtil.isBoss(boss) && EntityUtil.isBoss(bossUnderFire),
				"普通实体和首领使用真实标签判定");
		require(ResourceBreakUtil.state(boss).soulType().orElseThrow().value() == SoulTypes.FRACTURED_ECHO.get(),
				"首领默认分配残响");

		LcDamageUtil.setTheSoul(ordinary, 80);
		ResourceBreaks.setSoulType(ordinary, SoulTypes.FRACTURED_ECHO);
		LcDamageUtil.setTheSoul(ordinary, 0);
		LcDamageUtil.setTheSoul(boss, 0);
		checkWeakness(ordinary, "残响：耗尽时获得虚弱 I");
		near(1.05F, (float) ordinary.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER), "残响：耗尽时全伤害易伤 5%");
		require(ordinary.hurtServer(level, ordinary.damageSources().generic(), 10), "残响：实际生命伤害命中");
		near(39.5F, ordinary.getHealth(), "残响：10 点生命伤害放大为 10.5 点");
	}

	public boolean advance(ServerLevel level) {
		switch ((int) (level.getGameTime() - startTick)) {
			case HIT_TICK -> applyHits(level);
			// 在截止刻的前后各一刻读取，避免场景回调与实体 tick 在同刻的顺序影响断言。
			case RECOVERY_DELAY - 1 -> {
				expectResources(ordinary, 50, 0, "普通实体：满 10 秒前理智未恢复");
				expectResources(boss, 50, 0, "首领：满常规资源等待前保持初值");
			}
			case RECOVERY_DELAY + 1 -> {
				expectResources(ordinary, 52, 0, "普通实体：理智恢复 1 + 100 × 1%");
				expectResources(boss, 56, 0, "首领：理智恢复 1 + 100 × 5%");
				checkPausedTargets(0, 0);
				expectResources(shielded, 52, 51.8F, "护盾完全挡住资源伤害时，两项按期恢复");
				expectResources(bossUnderFire, bossRationalityAfterHit + 6, bossSoulAfterHit + 5,
						"首领受到生命、理智和灵魂伤害后仍按期恢复两项资源");
				LcDamageUtil.setRationality(ordinary, -5);
			}
			case HIT_TICK + RECOVERY_DELAY - 1 -> checkPausedTargets(0, 0);
			case HIT_TICK + RECOVERY_DELAY + 1 -> checkPausedTargets(2, 1.8F);
			case BOSS_DEPLETION_DELAY - 1 -> {
				near(0, LcDamageUtil.getTheSoul(boss), "首领：30 秒耗尽等待尚未到期");
				near(-5, LcDamageUtil.getRationality(ordinary), "负理智超过常规等待后仍无自然恢复");
				LcDamageUtil.setRationality(ordinary, 0);
			}
			case BOSS_DEPLETION_DELAY + 1 -> {
				near(5, LcDamageUtil.getTheSoul(boss), "首领：30 秒后灵魂恢复 1 + 80 × 5%");
				near(2, LcDamageUtil.getRationality(ordinary), "理智由其他来源恢复到零后可自然恢复");
				near(0, LcDamageUtil.getTheSoul(ordinary), "普通实体：首领等待结束时仍未恢复灵魂");
			}
			case DEPLETION_DELAY - 1 -> {
				near(0, LcDamageUtil.getTheSoul(ordinary), "普通实体：60 秒耗尽等待尚未到期");
				checkWeakness(ordinary, "残响：耗尽期间持续维持虚弱 I");
			}
			case DEPLETION_DELAY + 1 -> {
				near(1.8F, LcDamageUtil.getTheSoul(ordinary), "普通实体：60 秒后灵魂恢复 1 + 80 × 1%");
				checkWeakness(ordinary, "残响：部分回魂时仍维持虚弱 I");
				near(1.05F, (float) ordinary.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER),
						"残响：部分回魂时仍有 5% 易伤");
				LcDamageUtil.setTheSoul(ordinary, 80);
				require(!ResourceBreakUtil.state(ordinary).soulBroken(), "残响：灵魂回满解除耗尽");
				near(1, (float) ordinary.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER), "残响：灵魂回满移除易伤");
			}
			case DEPLETION_DELAY + 4 -> {
				require(!ordinary.hasEffect(MobEffects.WEAKNESS), "残响：灵魂回满后虚弱 I 到期");
				return true;
			}
		}

		return false;
	}

	public void teardown(ServerLevel level) {
		targets.forEach(Mob::discard);
		if (forced) {
			level.getChunkSource().updateChunkForced(TEST_CHUNK, false);
		}
	}

	private Mob spawn(ServerLevel level, EntityType<? extends Mob> type) {
		var target = Objects.requireNonNull(type.create(level, EntitySpawnReason.COMMAND));
		int index = targets.size();
		int x = 2 + 4 * (index % 4);
		int z = 3 + 6 * (index / 4);
		target.setPos(x, 80, z);
		target.setNoAi(true);
		target.setNoGravity(true);
		target.setPersistenceRequired();
		Objects.requireNonNull(target.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(100);
		Objects.requireNonNull(target.getAttribute(LcAttributes.MAX_RATIONALITY)).setBaseValue(100);
		Objects.requireNonNull(target.getAttribute(LcAttributes.MAX_THE_SOUL)).setBaseValue(80);
		target.setHealth(100);
		LcDamageUtil.refreshResources(target);
		targets.add(target);
		require(level.addFreshEntity(target), "恢复测试实体入场");
		LcDamageUtil.setRationality(target, 50);
		LcDamageUtil.setTheSoul(target, 50);
		return target;
	}

	private void applyHits(ServerLevel level) {
		float health = healthTarget.getHealth();
		require(healthTarget.hurtServer(level, healthTarget.damageSources().generic(), 4), "普通实体受到生命伤害");
		near(health - 4, healthTarget.getHealth(), "生命伤害实际扣除");
		require(spiritTarget.hurtServer(level, resourceHit(spiritTarget, LcDamageType.SPIRIT), 4), "普通实体受到理智伤害");
		require(soulTarget.hurtServer(level, resourceHit(soulTarget, LcDamageType.THE_SOUL), 4), "普通实体受到灵魂伤害");
		checkPausedTargets(0, 0);

		shielded.addEffect(new MobEffectInstance(LcMobEffects.SOUL_ABSORPTION_SHIELD, 100));
		var shields = shielded.getData(LcAttachmentTypes.LC_SHIELDS);
		shielded.setData(LcAttachmentTypes.LC_SHIELDS, shields.with(LcDamageType.THE_SOUL, new LcShieldState.Pool(10, 10)));
		shielded.hurtServer(level, resourceHit(shielded, LcDamageType.THE_SOUL), 4);
		near(2, shielded.getData(LcAttachmentTypes.LC_SHIELDS).get(LcDamageType.THE_SOUL).amount(),
				"护盾吸收了 8 点灵魂伤害");
		expectResources(shielded, 50, 50, "护盾完全挡住资源伤害");

		float bossHealth = bossUnderFire.getHealth();
		require(bossUnderFire.hurtServer(level, bossUnderFire.damageSources().generic(), 4)
				&& bossUnderFire.getHealth() < bossHealth, "首领实际损失生命");
		bossUnderFire.invulnerableTime = 0;
		require(bossUnderFire.hurtServer(level, resourceHit(bossUnderFire, LcDamageType.SPIRIT), 4), "首领受到理智伤害");
		bossUnderFire.invulnerableTime = 0;
		require(bossUnderFire.hurtServer(level, resourceHit(bossUnderFire, LcDamageType.THE_SOUL), 4), "首领受到灵魂伤害");
		bossRationalityAfterHit = LcDamageUtil.getRationality(bossUnderFire);
		bossSoulAfterHit = LcDamageUtil.getTheSoul(bossUnderFire);
		near(46, bossRationalityAfterHit, "首领实际损失理智");
		near(42, bossSoulAfterHit, "首领实际损失灵魂");
	}

	private static DamageSource resourceHit(Mob target, LcDamageType type) {
		var source = new DamageSource(target.damageSources().generic().typeHolder());
		source.lobecorp$setLcDamageType(type);
		return source;
	}

	private void checkPausedTargets(float rationalityGain, float soulGain) {
		expectResources(healthTarget, 50 + rationalityGain, 50 + soulGain, "生命伤害后两项恢复计时");
		expectResources(spiritTarget, 46 + rationalityGain, 50 + soulGain, "理智伤害后两项恢复计时");
		expectResources(soulTarget, 50 + rationalityGain, 42 + soulGain, "灵魂伤害后两项恢复计时");
	}

	private void expectResources(Mob target, float rationality, float soul, String label) {
		near(rationality, LcDamageUtil.getRationality(target), label + "（理智）");
		near(soul, LcDamageUtil.getTheSoul(target), label + "（灵魂）");
	}

	private void checkWeakness(Mob target, String label) {
		var weakness = target.getEffect(MobEffects.WEAKNESS);
		require(weakness != null && weakness.getAmplifier() == 0, label);
	}

	private void near(float expected, float actual, String label) {
		require(Math.abs(expected - actual) < EPSILON, label + "，预期=" + expected + "，实际=" + actual);
	}

	private void require(boolean passed, String label) {
		if (!passed) {
			throw new AssertionError(label);
		}

		checks++;
		Lobecorp.LOGGER.info("灵魂恢复无头测试：{}", label);
	}
}
