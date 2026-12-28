package org.unitego.lobecorp.world.entity.bench;

import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationPhase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

public class SolemnFireScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.solemn-fire";
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor("lobecorp.solemn_fire.verified", "count", MetricDirection.NEUTRAL);
	private final List<LcDamageType> hits = new ArrayList<>();
	private final Consumer<LivingIncomingDamageEvent> listener = this::hit;
	private FakePlayer player;
	private LivingEntity target;
	private ItemStack main;
	private ItemStack off;
	private boolean forced;
	private boolean paired;
	private int tick;
	private int checks;
	private long sequence;
	private long use;
	private UUID aim;

	@Override
	public void setup(BenchServerContext context) {
		var level = context.level();
		forced = level.getChunkSource().updateChunkForced(new ChunkPos(0, 0), true);
		level.getChunk(0, 0);
		player = FakePlayerFactory.getMinecraft(level);
		main = player.getMainHandItem().copy();
		off = player.getOffhandItem().copy();
		player.setPos(8, 80, 8);
		player.setYRot(0);
		player.setXRot(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, weapon(EgoWeaponItems.SOLEMN_LAMENT_BLACK.get()));
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		ItemOperations.refreshSources(player);
		var pig = Objects.requireNonNull(EntityType.PIG.create(level, EntitySpawnReason.COMMAND));
		pig.setNoAi(true);
		pig.setNoGravity(true);
		pig.setPos(8, player.getEyeY() - .3, 11);
		Objects.requireNonNull(pig.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(200);
		pig.setHealth(200);
		target = pig;
		require(level.addFreshEntity(pig), "靶标入场");
		NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, listener);
	}

	private static ItemStack weapon(net.minecraft.world.item.Item weapon) {
		var stack = weapon.getDefaultInstance();
		stack.set(LcDataComponents.VIRTUE_REQUIREMENTS, VirtueRequirements.NONE);
		return stack;
	}

	private void hit(LivingIncomingDamageEvent event) {
		if (event.getEntity() == target && event.getSource().getEntity() == player) {
			hits.add(event.getSource().is(LcDamageType.SPIRIT.getTag()) ? LcDamageType.SPIRIT : LcDamageType.EROSION);
		}
	}

	@Override
	public BenchStepResult stabilize(BenchServerContext context) {
		return context.level().areEntitiesActuallyLoadedAndTicking(new ChunkPos(0, 0)) ? BenchStepResult.COMPLETE : BenchStepResult.CONTINUE;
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
		target.setDeltaMovement(0, 0, 0);
		target.setPos(8, player.getEyeY() - .3, 11);
		var gun = EgoWeaponItems.SOLEMN_LAMENT_BLACK.get();
		double rate = IEgoWeapon.require(gun).cadence().animationRate(player, InteractionHand.MAIN_HAND);
		int fire = 2 + (int) Math.ceil(4.3334 / rate);
		int second = fire + (int) Math.ceil(2 / rate);
		int end = fire + (int) Math.ceil((paired ? 9.5 : 10) / rate);
		int visualEnd = fire + (int) Math.ceil((paired ? 12.5 : 10) / rate);
		String prefix = paired ? "double_fire_" : "single_fire_";
		if (tick == 0) {
			click();
			require(active().isEmpty(), "未瞄准左键");
		}
		if (tick == 2) {
			use = ++sequence;
			input(ItemOperation.USE, ItemOperationPhase.PRESS, use);
			aim = active().stream().filter(frame -> frame.animationName().equals(prefix + "1")).findFirst().orElseThrow().instanceId();
			click();
			require(active().size() == 1, "抬手中左键");
		}
		if (tick == fire - 1 && tick > 2) {
			click();
			require(active().size() == 1, "开火门槛前一刻仍保持抬手");
		}
		if (tick == fire) {
			require(hits.isEmpty(), "开火前无命中");
			click();
			require(active().stream().anyMatch(frame -> frame.animationName().equals(prefix + "2")), "射击开始");
		}
		if (tick == fire + 1) {
			require(hits.equals(List.of(paired ? LcDamageType.SPIRIT : LcDamageType.EROSION)), "首枪来源 " + hits);
			click();
			if (paired) {
				input(ItemOperation.USE, ItemOperationPhase.RELEASE, use);
			}
		}
		if (paired && tick == second + 1) {
			require(hits.equals(List.of(LcDamageType.SPIRIT, LcDamageType.EROSION)), "松手后第二枪 " + hits);
		}
		if (paired && tick == end - 1) {
			require(active().stream().noneMatch(frame -> frame.animationName().equals(prefix + "3")), "双持射击还未结束");
		}
		if (tick == end) {
			var frames = active();
			if (paired) {
				require(frames.stream().anyMatch(frame -> frame.animationName().equals(prefix + "3")), "双持提前进入收枪");
				if (visualEnd > end) {
					require(frames.stream().anyMatch(frame -> frame.animationName().equals(prefix + "2")), "原射击片段仍在播放");
				}
			} else {
				require(frames.size() == 1 && frames.getFirst().animationName().equals(prefix + "1"), "单持回到瞄准");
				require(frames.getFirst().instanceId().equals(aim), "持续按住保持原瞄准实例");
				input(ItemOperation.USE, ItemOperationPhase.RELEASE, use);
			}
		}
		if (paired && tick == visualEnd + 1) {
			require(active().stream().noneMatch(frame -> frame.animationName().equals(prefix + "2")), "双持射击片段自然结束");
		}
		if (tick > end + 20) {
			require(active().isEmpty() && hits.size() == (paired ? 2 : 1), "收手结束，额外出枪检查");
			if (paired) {
				context.metrics().record(VERIFIED, checks);
				return BenchStepResult.COMPLETE;
			}
			paired = true;
			hits.clear();
			player.setItemInHand(InteractionHand.OFF_HAND, weapon(EgoWeaponItems.SOLEMN_LAMENT_WHITE.get()));
			ItemOperations.refreshSources(player);
			tick = 0;
		} else {
			tick++;
		}
		return BenchStepResult.CONTINUE;
	}

	private List<LcAnimationSnapshot> active() {
		return LcServerAnimations.snapshots(player).stream().filter(frame -> !frame.stopped()).toList();
	}

	private void click() {
		long press = ++sequence;
		input(ItemOperation.ATTACK, ItemOperationPhase.PRESS, press);
		input(ItemOperation.ATTACK, ItemOperationPhase.RELEASE, press);
	}

	private void input(ItemOperation operation, ItemOperationPhase phase, long press) {
		ItemOperations.receive(player, InteractionHand.MAIN_HAND, operation, phase, press);
		if (paired) {
			ItemOperations.receive(player, InteractionHand.OFF_HAND, operation, phase, press);
		}
	}

	private void require(boolean condition, String description) {
		if (!condition) {
			throw new AssertionError(description + "，双持=" + paired + "，场景刻=" + tick);
		}
		checks++;
	}

	@Override
	public void verify(BenchServerContext context) {
		require(paired && checks >= 16, "双持与单持均完成");
	}

	@Override
	public void teardown(BenchServerContext context) {
		NeoForge.EVENT_BUS.unregister(listener);
		EntitySkillUtil.clearTemporaryState(player);
		player.setItemInHand(InteractionHand.MAIN_HAND, main);
		player.setItemInHand(InteractionHand.OFF_HAND, off);
		target.discard();
		if (forced) {
			context.level().getChunkSource().updateChunkForced(new ChunkPos(0, 0), false);
		}
	}
}
