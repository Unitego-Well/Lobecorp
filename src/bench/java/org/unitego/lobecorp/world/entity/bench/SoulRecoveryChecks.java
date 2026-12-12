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
				"Regular mobs and bosses are classified by actual tags");
		require(ResourceBreakUtil.state(boss).soulType().orElseThrow().value() == SoulTypes.FRACTURED_ECHO.get(),
				"Bosses receive Echo by default");

		LcDamageUtil.setTheSoul(ordinary, 80);
		ResourceBreaks.setSoulType(ordinary, SoulTypes.FRACTURED_ECHO);
		LcDamageUtil.setTheSoul(ordinary, 0);
		LcDamageUtil.setTheSoul(boss, 0);
		checkWeakness(ordinary, "Echo: depletion applies Weakness I");
		near(1.05F, (float) ordinary.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER), "Echo: depletion increases all damage taken by 5%");
		require(ordinary.hurtServer(level, ordinary.damageSources().generic(), 10), "Echo: health damage hit was accepted");
		near(39.5F, ordinary.getHealth(), "Echo: 10 health damage increases to 10.5");
	}

	public boolean advance(ServerLevel level) {
		switch ((int) (level.getGameTime() - startTick)) {
			case HIT_TICK -> applyHits(level);
			// 在截止刻的前后各一刻读取，避免场景回调与实体 tick 在同刻的顺序影响断言。
			case RECOVERY_DELAY - 1 -> {
				expectResources(ordinary, 50, 0, "Regular mob: rationality does not recover before 10 seconds");
				expectResources(boss, 50, 0, "Boss: initial values persist until the normal resource delay expires");
			}
			case RECOVERY_DELAY + 1 -> {
				expectResources(ordinary, 52, 0, "Regular mob: rationality recovers by 1 + 100 * 1%");
				expectResources(boss, 56, 0, "Boss: rationality recovers by 1 + 100 * 5%");
				checkPausedTargets(0, 0);
				expectResources(shielded, 52, 51.8F, "Both resources recover on schedule when the shield blocks all resource damage");
				expectResources(bossUnderFire, bossRationalityAfterHit + 6, bossSoulAfterHit + 5,
						"Boss recovers both resources on schedule after taking health, rationality, and soul damage");
				LcDamageUtil.setRationality(ordinary, -5);
			}
			case HIT_TICK + RECOVERY_DELAY - 1 -> checkPausedTargets(0, 0);
			case HIT_TICK + RECOVERY_DELAY + 1 -> checkPausedTargets(2, 1.8F);
			case BOSS_DEPLETION_DELAY - 1 -> {
				near(0, LcDamageUtil.getTheSoul(boss), "Boss: 30-second depletion delay has not expired");
				near(-5, LcDamageUtil.getRationality(ordinary), "Negative rationality does not recover naturally after the normal delay");
				LcDamageUtil.setRationality(ordinary, 0);
			}
			case BOSS_DEPLETION_DELAY + 1 -> {
				near(5, LcDamageUtil.getTheSoul(boss), "Boss: soul recovers by 1 + 80 * 5% after 30 seconds");
				near(2, LcDamageUtil.getRationality(ordinary), "Rationality can recover naturally after another source restores it to zero");
				near(0, LcDamageUtil.getTheSoul(ordinary), "Regular mob: soul has not recovered when the boss delay ends");
			}
			case DEPLETION_DELAY - 1 -> {
				near(0, LcDamageUtil.getTheSoul(ordinary), "Regular mob: 60-second depletion delay has not expired");
				checkWeakness(ordinary, "Echo: Weakness I persists during depletion");
			}
			case DEPLETION_DELAY + 1 -> {
				near(1.8F, LcDamageUtil.getTheSoul(ordinary), "Regular mob: soul recovers by 1 + 80 * 1% after 60 seconds");
				checkWeakness(ordinary, "Echo: Weakness I persists after partial soul recovery");
				near(1.05F, (float) ordinary.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER),
						"Echo: the 5% damage vulnerability persists after partial soul recovery");
				LcDamageUtil.setTheSoul(ordinary, 80);
				require(!ResourceBreakUtil.state(ordinary).soulBroken(), "Echo: full soul recovery clears depletion");
				near(1, (float) ordinary.getAttributeValue(LcAttributes.DAMAGE_TAKEN_MULTIPLIER), "Echo: full soul recovery removes damage vulnerability");
			}
			case DEPLETION_DELAY + 4 -> {
				require(!ordinary.hasEffect(MobEffects.WEAKNESS), "Echo: Weakness I expires after full soul recovery");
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
		require(level.addFreshEntity(target), "Recovery test entity spawned");
		LcDamageUtil.setRationality(target, 50);
		LcDamageUtil.setTheSoul(target, 50);
		return target;
	}

	private void applyHits(ServerLevel level) {
		float health = healthTarget.getHealth();
		require(healthTarget.hurtServer(level, healthTarget.damageSources().generic(), 4), "Regular mob takes health damage");
		near(health - 4, healthTarget.getHealth(), "Health damage reduces current health");
		require(spiritTarget.hurtServer(level, resourceHit(spiritTarget, LcDamageType.SPIRIT), 4), "Regular mob takes rationality damage");
		require(soulTarget.hurtServer(level, resourceHit(soulTarget, LcDamageType.THE_SOUL), 4), "Regular mob takes soul damage");
		checkPausedTargets(0, 0);

		shielded.addEffect(new MobEffectInstance(LcMobEffects.SOUL_ABSORPTION_SHIELD, 100));
		var shields = shielded.getData(LcAttachmentTypes.LC_SHIELDS);
		shielded.setData(LcAttachmentTypes.LC_SHIELDS, shields.with(LcDamageType.THE_SOUL, new LcShieldState.Pool(10, 10)));
		shielded.hurtServer(level, resourceHit(shielded, LcDamageType.THE_SOUL), 4);
		near(2, shielded.getData(LcAttachmentTypes.LC_SHIELDS).get(LcDamageType.THE_SOUL).amount(),
				"Shield absorbs 8 soul damage");
		expectResources(shielded, 50, 50, "Shield blocks all resource damage");

		float bossHealth = bossUnderFire.getHealth();
		require(bossUnderFire.hurtServer(level, bossUnderFire.damageSources().generic(), 4)
				&& bossUnderFire.getHealth() < bossHealth, "Boss loses health");
		bossUnderFire.invulnerableTime = 0;
		require(bossUnderFire.hurtServer(level, resourceHit(bossUnderFire, LcDamageType.SPIRIT), 4), "Boss takes rationality damage");
		bossUnderFire.invulnerableTime = 0;
		require(bossUnderFire.hurtServer(level, resourceHit(bossUnderFire, LcDamageType.THE_SOUL), 4), "Boss takes soul damage");
		bossRationalityAfterHit = LcDamageUtil.getRationality(bossUnderFire);
		bossSoulAfterHit = LcDamageUtil.getTheSoul(bossUnderFire);
		near(46, bossRationalityAfterHit, "Boss loses rationality");
		near(42, bossSoulAfterHit, "Boss loses soul");
	}

	private static DamageSource resourceHit(Mob target, LcDamageType type) {
		var source = new DamageSource(target.damageSources().generic().typeHolder());
		source.lobecorp$setLcDamageType(type);
		return source;
	}

	private void checkPausedTargets(float rationalityGain, float soulGain) {
		expectResources(healthTarget, 50 + rationalityGain, 50 + soulGain, "Recovery timing for both resources after health damage");
		expectResources(spiritTarget, 46 + rationalityGain, 50 + soulGain, "Recovery timing for both resources after rationality damage");
		expectResources(soulTarget, 50 + rationalityGain, 42 + soulGain, "Recovery timing for both resources after soul damage");
	}

	private void expectResources(Mob target, float rationality, float soul, String label) {
		near(rationality, LcDamageUtil.getRationality(target), label + " (rationality)");
		near(soul, LcDamageUtil.getTheSoul(target), label + " (soul)");
	}

	private void checkWeakness(Mob target, String label) {
		var weakness = target.getEffect(MobEffects.WEAKNESS);
		require(weakness != null && weakness.getAmplifier() == 0, label);
	}

	private void near(float expected, float actual, String label) {
		require(Math.abs(expected - actual) < EPSILON, label + ", expected=" + expected + ", actual=" + actual);
	}

	private void require(boolean passed, String label) {
		if (!passed) {
			throw new AssertionError(label);
		}

		checks++;
		Lobecorp.LOGGER.info("Headless soul recovery check: {}", label);
	}
}
