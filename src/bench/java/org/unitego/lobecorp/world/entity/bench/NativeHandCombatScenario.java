package org.unitego.lobecorp.world.entity.bench;

import org.unitego.lobecorp.world.item.equipment.weapon.IntegratedWeaponOperations;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.item.operation.ItemOperation;

import java.util.Objects;

public class NativeHandCombatScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.native-hand-combat";
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor(
			"lobecorp.native_hand_combat.verified", "count", MetricDirection.NEUTRAL);
	private static final int MEASURE_TICKS = 100;
	private static final int ATTACKS_PER_TICK = 5;
	private FakePlayer player;
	private Pig target;
	private int ticks;
	private int checks;

	@Override
	public void setup(BenchServerContext context) {
		var level = context.level();
		player = FakePlayerFactory.getMinecraft(level);
		player.setPos(8, 80, 8);
		player.setOnGround(true);
		target = Objects.requireNonNull(EntityType.PIG.create(level, EntitySpawnReason.COMMAND));
		target.setPos(player.getX() + 1, player.getY(), player.getZ());
		target.setNoAi(true);
		target.setNoGravity(true);
		require(level.addFreshEntity(target), "生成近战目标");
	}

	@Override
	public BenchStepResult stabilize(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult warmup(BenchServerContext context) {
		var weapon = EgoWeaponItems.PENITENCE.get();
		var stack = weapon.getDefaultInstance();
		require(((IntegratedWeaponOperations) IEgoWeapon.require(weapon)).operation(stack, ItemOperation.ATTACK, InteractionHand.MAIN_HAND) == null, "未声明攻击回退原版");
		var custom = EgoWeaponItems.SOLEMN_LAMENT_BLACK.get();
		require(((IntegratedWeaponOperations) IEgoWeapon.require(custom)).operation(custom.getDefaultInstance(), ItemOperation.ATTACK, InteractionHand.MAIN_HAND) != null,
				"自定义攻击保留技能绑定");
		var mainSpeed = Objects.requireNonNull(player.getAttribute(LcAttributes.ATTACK_SPEED_MAIN_HAND));
		var offSpeed = Objects.requireNonNull(player.getAttribute(LcAttributes.ATTACK_SPEED_OFF_HAND));
		var mainDamage = Objects.requireNonNull(player.getAttribute(LcAttributes.ATTACK_DAMAGE_MAIN_HAND));
		var offDamage = Objects.requireNonNull(player.getAttribute(LcAttributes.ATTACK_DAMAGE_OFF_HAND));
		mainSpeed.setBaseValue(16);
		mainDamage.setBaseValue(5);
		require(player.getCurrentItemAttackStrengthDelay() == 1, "主手攻速缩短原版冷却");
		var mainHit = strike(EquipmentSlot.MAINHAND);
		require(mainHit > 2, "主手伤害进入原版突刺");
		var offHit = strike(EquipmentSlot.OFFHAND);
		require(offHit < mainHit, "副手突刺不读取主手专属属性");
		offSpeed.setBaseValue(36);
		var fastOffHit = strike(EquipmentSlot.OFFHAND);
		require(fastOffHit > offHit, "副手攻速改变原版充能伤害");
		offDamage.setBaseValue(5);
		require(strike(EquipmentSlot.OFFHAND) > fastOffHit, "副手伤害进入原版突刺");
		require(player.getCurrentItemAttackStrengthDelay() == 1, "突刺结束后恢复主手冷却查询");
		mainSpeed.setBaseValue(0);
		mainDamage.setBaseValue(0);
		offSpeed.setBaseValue(0);
		offDamage.setBaseValue(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult measure(BenchServerContext context) {
		target.setHealth(target.getMaxHealth());
		target.setPos(player.getX() + 1, player.getY(), player.getZ());
		for (var attack = 0; attack < ATTACKS_PER_TICK; attack++) {
			player.attack(target);
		}
		if (++ticks == MEASURE_TICKS) {
			require(target.getLastHurtByMob() == player, "原版左键命中普通 EGO 武器的目标");
			require(EntitySkillUtil.getActiveSkills(player).isEmpty(), "普通近战连点未启动技能");
			context.metrics().record(VERIFIED, checks);
			return BenchStepResult.COMPLETE;
		}
		return BenchStepResult.CONTINUE;
	}

	@Override
	public void teardown(BenchServerContext context) {
		target.discard();
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	private float strike(EquipmentSlot slot) {
		player.resetAttackStrengthTicker();
		target.invulnerableTime = 0;
		target.setHealth(target.getMaxHealth());
		player.stabAttack(slot, target, 2, true, false, false);
		return target.getMaxHealth() - target.getHealth();
	}

	private void require(boolean passed, String detail) {
		if (!passed) {
			throw new AssertionError(detail);
		}
		checks++;
	}
}
