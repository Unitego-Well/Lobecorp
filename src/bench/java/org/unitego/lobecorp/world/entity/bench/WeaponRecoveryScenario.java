package org.unitego.lobecorp.world.entity.bench;

import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

public class WeaponRecoveryScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.weapon-recovery";
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor("lobecorp.weapon_recovery.verified", "count", MetricDirection.NEUTRAL);
	private static final Input WALK = new Input(true, false, false, false, false, false, false);
	private FakePlayer player;
	private ItemStack previous;
	private int tick;
	private int checks;
	private long sequence;

	@Override
	public void setup(BenchServerContext context) {
		player = FakePlayerFactory.getMinecraft(context.level());
		previous = player.getMainHandItem();
		var gun = EgoWeaponItems.SOLEMN_LAMENT_BLACK.get().getDefaultInstance();
		gun.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.NONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, gun);
		ItemOperations.refreshSources(player);
	}

	@Override
	public BenchStepResult stabilize(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult warmup(BenchServerContext context) {
		return BenchStepResult.COMPLETE;
	}

	@Override
	public BenchStepResult measure(BenchServerContext context) {
		player.tickCount++;
		EntitySkillUtil.tick(player);
		ItemOperations.tick(player);
		switch (tick++) {
			case 0 -> press();
			case 1 -> {
				release();
				require(lowering(), "抬手未完成也进入收枪");
				press();
			}
			case 12 -> {
				release();
				require(lowering(), "站立时收枪进入普通后摇");
			}
			case 18 -> {
				require(lowering(), "站立时收招继续播放");
				player.setLastClientInput(WALK);
			}
			case 19 -> {
				require(!lowering() && fading(), "移动当刻开始淡出");
				press();
			}
			case 31 -> {
				release();
				require(!lowering() && fading(), "已在移动时直接开始淡出");
				player.setLastClientInput(Input.EMPTY);
			}
			case 33 -> press();
			case 45 -> {
				release();
				require(lowering(), "接续前收招有效");
				press();
				require(!lowering() && fading() && player.isUsingItem(), "重新瞄准接续并保留新使用状态");
			}
			case 57 -> {
				release();
				require(lowering(), "接续后的技能可正常收招");
			}
			case 74 -> {
				require(!lowering() && EntitySkillUtil.getActiveSkills(player).isEmpty(), "站立收招自然结束");
				context.metrics().record(VERIFIED, checks);
				return BenchStepResult.COMPLETE;
			}
		}
		return BenchStepResult.CONTINUE;
	}

	private void press() {
		ItemOperations.receive(player, InteractionHand.MAIN_HAND, ItemOperation.USE, ItemOperationPhase.PRESS, ++sequence);
	}

	private void release() {
		ItemOperations.receive(player, InteractionHand.MAIN_HAND, ItemOperation.USE, ItemOperationPhase.RELEASE, sequence);
	}

	private boolean lowering() {
		return EntitySkillUtil.getActiveSkills(player).stream().anyMatch(runtime -> runtime.isOrdinaryWeaponRecovery())
				&& LcServerAnimations.snapshots(player).stream().anyMatch(frame -> frame.animationName().equals("single_fire_3") && !frame.stopped());
	}

	private boolean fading() {
		return LcServerAnimations.snapshots(player).stream().anyMatch(frame -> frame.animationName().equals("single_fire_3")
				&& frame.stopped() && frame.termination().allowsFade() && frame.stoppedTick() == player.level().getGameTime());
	}

	private void require(boolean passed, String detail) {
		if (!passed) {
			throw new AssertionError(detail + "，场景刻=" + tick);
		}
		checks++;
	}

	@Override
	public void verify(BenchServerContext context) {
		require(checks == 9, "完成全部收招检查");
	}

	@Override
	public void teardown(BenchServerContext context) {
		player.setLastClientInput(Input.EMPTY);
		EntitySkillUtil.clearTemporaryState(player);
		player.setItemInHand(InteractionHand.MAIN_HAND, previous);
	}
}
