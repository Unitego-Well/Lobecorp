package org.unitego.lobecorp.world.entity.bench;

import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.ResourceBreaks;
import org.unitego.lobecorp.config.server.ShieldConfig;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.entity.SoulTypes;
import org.unitego.lobecorp.registry.world.effect.LcMobEffects;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.world.entity.damage.LcShieldState;

import java.util.Objects;
import java.util.function.Consumer;

public class SoulOverflowScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.soul-overflow";
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor(
			"lobecorp.soul_overflow.verified", "count", MetricDirection.NEUTRAL);
	private static final float EPSILON = 0.0001F;
	private final SoulRecoveryChecks recovery = new SoulRecoveryChecks();
	private int checks;
	private boolean overflowChecked;

	@Override
	public void setup(BenchServerContext context) {
		recovery.setup(context.level());
	}

	@Override
	public BenchStepResult stabilize(BenchServerContext context) {
		return recovery.ready(context.level()) ? BenchStepResult.COMPLETE : BenchStepResult.CONTINUE;
	}

	@Override
	public BenchStepResult warmup(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult measure(BenchServerContext context) {
		var level = context.level();
		if (!overflowChecked) {
			checkOverflow(level);
			recovery.start(level);
			overflowChecked = true;
		}

		if (!recovery.advance(level)) {
			return BenchStepResult.CONTINUE;
		}

		context.metrics().record(VERIFIED, checks + recovery.checks());
		return BenchStepResult.COMPLETE;
	}

	@Override
	public void verify(BenchServerContext context) {
		Lobecorp.LOGGER.info("Headless soul tests complete: {} assertions, {} for overflow and {} for vulnerability and recovery",
				checks + recovery.checks(), checks, recovery.checks());
	}

	@Override
	public void teardown(BenchServerContext context) {
		recovery.teardown(context.level());
	}

	private void checkOverflow(ServerLevel level) {
		var target = Objects.requireNonNull(EntityType.PIG.create(level, EntitySpawnReason.COMMAND));
		Objects.requireNonNull(target.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(100);
		Objects.requireNonNull(target.getAttribute(LcAttributes.MAX_THE_SOUL)).setBaseValue(20);
		ResourceBreaks.setSoulType(target, SoulTypes.FINAL_CURTAIN);
		try {
			checkAcceptedDamage(level, target);
			checkRejectedDamage(level, target);
		} finally {
			target.discard();
		}
	}

	private void checkAcceptedDamage(ServerLevel level, LivingEntity target) {
		reset(target, 8);
		require(target.hurtServer(level, source(target, false), 4), "Exact depletion: hit accepted");
		near(0, LcDamageUtil.getTheSoul(target), "Exact depletion: soul reaches zero");
		near(90, target.getHealth(), "Exact depletion: health is reduced only by the lower maximum");
		require(ResourceBreakUtil.state(target).soulBroken(), "Exact depletion: soul depletion state entered");

		reset(target, 3);
		target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 4));
		target.setAbsorptionAmount(10);
		target.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 4));
		require(target.hurtServer(level, source(target, false), 4), "First overflow: hit accepted");
		near(0, LcDamageUtil.getTheSoul(target), "First overflow: remaining 3 soul consumed");
		near(90, target.getMaxHealth(), "First overflow: uses the max health after depletion");
		near(67.5F, target.getHealth(), "First overflow: 5 / 20 * 90");
		near(10, target.getAbsorptionAmount(), "First overflow: absorption hearts unchanged");

		target.invulnerableTime = 0;
		LcDamageUtil.setTheSoul(target, 10);
		target.setHealth(80);
		require(target.hurtServer(level, source(target, false), 4), "After depletion: hit accepted");
		near(1.2F, LcDamageUtil.getTheSoul(target), "After depletion: recovered soul takes the damage first, with 10% increased damage taken");
		near(80, target.getHealth(), "After depletion: recovered soul covers all damage from this hit");
		near(10, target.getAbsorptionAmount(), "After depletion: absorption hearts unchanged");

		reset(target, 3);
		require(!ShieldConfig.ENABLE_SHIELD_DAMAGE_IMMUNITY.get(), "Isolated test uses the default shield break rules");
		target.addEffect(new MobEffectInstance(LcMobEffects.SOUL_ABSORPTION_SHIELD, 200));
		var shields = target.getData(LcAttachmentTypes.LC_SHIELDS);
		target.setData(LcAttachmentTypes.LC_SHIELDS, shields.with(LcDamageType.THE_SOUL, new LcShieldState.Pool(2, 10)));
		require(target.hurtServer(level, source(target, false), 4), "Soul shield: hit accepted");
		near(0, LcDamageUtil.getTheSoul(target), "Soul shield: remaining soul consumed");
		near(76.5F, target.getHealth(), "Soul shield: only 8 - 2 - 3 converts to health damage, with no double mitigation");

		reset(target, 0);
		target.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0));
		target.setHealth(90);
		require(target.hurtServer(level, source(target, true), 5), "Mixed damage: hit accepted");
		near(36.1F, target.getHealth(), "Mixed damage: physical 5.5 * 80%, soul 11 / 20 * 90");
	}

	private void checkRejectedDamage(ServerLevel level, LivingEntity target) {
		reset(target, 3);
		var canceled = source(target, false);
		Consumer<LivingIncomingDamageEvent> cancel = event -> {
			if (event.getEntity() == target && event.getSource() == canceled) {
				event.setCanceled(true);
			}
		};
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LivingIncomingDamageEvent.class, cancel);
		try {
			assertRejected(level, target, canceled, "Inbound damage cancellation");
		} finally {
			NeoForge.EVENT_BUS.unregister(cancel);
		}

		target.setInvulnerable(true);
		try {
			assertRejected(level, target, source(target, false), "Invulnerability");
		} finally {
			target.setInvulnerable(false);
		}

		reset(target, 20);
		require(target.hurtServer(level, source(target, false), 4), "Invulnerability frames: initial hit accepted");
		assertRejected(level, target, source(target, false), "Invulnerability frames");
	}

	private void assertRejected(ServerLevel level, LivingEntity target, DamageSource source, String label) {
		float health = target.getHealth();
		float soul = LcDamageUtil.getTheSoul(target);
		require(!target.hurtServer(level, source, 4), label + ": hit rejected");
		near(health, target.getHealth(), label + ": health unchanged");
		near(soul, LcDamageUtil.getTheSoul(target), label + ": soul unchanged");
	}

	private static DamageSource source(LivingEntity target, boolean mixed) {
		var source = new DamageSource(target.damageSources().generic().typeHolder());
		source.lobecorp$setLcDamageType(LcDamageType.THE_SOUL);
		if (mixed) {
			source.lobecorp$addLcDamageType(LcDamageType.PHYSICS);
		}
		return source;
	}

	private static void reset(LivingEntity target, float soul) {
		target.removeAllEffects();
		target.invulnerableTime = 0;
		LcDamageUtil.setTheSoul(target, 20);
		LcDamageUtil.setTheSoul(target, soul);
		target.setHealth(target.getMaxHealth());
	}

	private void near(float expected, float actual, String label) {
		require(Math.abs(expected - actual) < EPSILON, label + ": expected=" + expected + ", actual=" + actual);
		Lobecorp.LOGGER.info("Soul overflow check: {}, actual={}", label, actual);
	}

	private void require(boolean condition, String label) {
		if (!condition) {
			throw new AssertionError(label);
		}
		checks++;
	}
}
