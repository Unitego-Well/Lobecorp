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
		Lobecorp.LOGGER.info("灵魂无头测试完成，共 {} 项断言，其中溢出 {} 项，易伤与恢复 {} 项",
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
		require(target.hurtServer(level, source(target, false), 4), "恰好打空：命中被接受");
		near(0, LcDamageUtil.getTheSoul(target), "恰好打空：灵魂归零");
		near(90, target.getHealth(), "恰好打空：仅压低生命上限");
		require(ResourceBreakUtil.state(target).soulBroken(), "恰好打空：进入耗尽");

		reset(target, 3);
		target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 4));
		target.setAbsorptionAmount(10);
		target.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 4));
		require(target.hurtServer(level, source(target, false), 4), "首次溢出：命中被接受");
		near(0, LcDamageUtil.getTheSoul(target), "首次溢出：扣完剩余 3 点灵魂");
		near(90, target.getMaxHealth(), "首次溢出：采用破防后生命上限");
		near(67.5F, target.getHealth(), "首次溢出：5 / 20 × 90");
		near(10, target.getAbsorptionAmount(), "首次溢出：黄心不扣");

		target.invulnerableTime = 0;
		LcDamageUtil.setTheSoul(target, 10);
		target.setHealth(80);
		require(target.hurtServer(level, source(target, false), 4), "耗尽后：命中被接受");
		near(1.2F, LcDamageUtil.getTheSoul(target), "耗尽后：先扣恢复的灵魂，承伤提高 10%");
		near(80, target.getHealth(), "耗尽后：恢复的灵魂足以承受本次伤害");
		near(10, target.getAbsorptionAmount(), "耗尽后：黄心不扣");

		reset(target, 3);
		require(!ShieldConfig.ENABLE_SHIELD_DAMAGE_IMMUNITY.get(), "独立测试使用默认破盾规则");
		target.addEffect(new MobEffectInstance(LcMobEffects.SOUL_ABSORPTION_SHIELD, 200));
		var shields = target.getData(LcAttachmentTypes.LC_SHIELDS);
		target.setData(LcAttachmentTypes.LC_SHIELDS, shields.with(LcDamageType.THE_SOUL, new LcShieldState.Pool(2, 10)));
		require(target.hurtServer(level, source(target, false), 4), "灵魂护盾：命中被接受");
		near(0, LcDamageUtil.getTheSoul(target), "灵魂护盾：扣完剩余灵魂");
		near(76.5F, target.getHealth(), "灵魂护盾：只换算 8 − 2 − 3，未重复减伤");

		reset(target, 0);
		target.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0));
		target.setHealth(90);
		require(target.hurtServer(level, source(target, true), 5), "混合：命中被接受");
		near(36.1F, target.getHealth(), "混合：物理 5.5 × 80%，灵魂 11 / 20 × 90");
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
			assertRejected(level, target, canceled, "入站取消");
		} finally {
			NeoForge.EVENT_BUS.unregister(cancel);
		}

		target.setInvulnerable(true);
		try {
			assertRejected(level, target, source(target, false), "无敌免疫");
		} finally {
			target.setInvulnerable(false);
		}

		reset(target, 20);
		require(target.hurtServer(level, source(target, false), 4), "无敌帧：先建立一次受击");
		assertRejected(level, target, source(target, false), "无敌帧");
	}

	private void assertRejected(ServerLevel level, LivingEntity target, DamageSource source, String label) {
		float health = target.getHealth();
		float soul = LcDamageUtil.getTheSoul(target);
		require(!target.hurtServer(level, source, 4), label + "：命中被拒绝");
		near(health, target.getHealth(), label + "：生命不变");
		near(soul, LcDamageUtil.getTheSoul(target), label + "：灵魂不变");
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
		require(Math.abs(expected - actual) < EPSILON, label + "：预期=" + expected + "，实际=" + actual);
		Lobecorp.LOGGER.info("灵魂溢出测试：{}，实际={}", label, actual);
	}

	private void require(boolean condition, String label) {
		if (!condition) {
			throw new AssertionError(label);
		}
		checks++;
	}
}
