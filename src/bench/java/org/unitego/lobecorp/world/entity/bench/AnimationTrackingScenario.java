package org.unitego.lobecorp.world.entity.bench;

import com.zhongbai233.bench.api.BenchMetricDescriptor;
import com.zhongbai233.bench.api.MetricDirection;
import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.unitego.lobecorp.animation.hitbox.AnimationHitboxRuntime;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.network.tc.HitboxBindingPayload;
import org.unitego.lobecorp.network.tc.HitboxCreatePayload;
import org.unitego.lobecorp.network.tc.HitboxRemovePayload;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxDebugSync;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AnimationTrackingScenario implements BenchServerScenario {
	public static final String ID = "lobecorp.animation-tracking";
	private static final BenchMetricDescriptor VERIFIED = new BenchMetricDescriptor("lobecorp.animation_tracking.verified", "count", MetricDirection.NEUTRAL);
	private int checks;

	@Override
	public void setup(BenchServerContext context) {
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
		var level = context.level();
		var owner = FakePlayerFactory.getMinecraft(level);
		var playback = Objects.requireNonNull(LcServerAnimations.play(owner, EgoWeaponAnimationDefinitions.LIFE_FOR_A_DAREDEVIL_ATTACK_0));
		var template = new HitboxTemplate(new BoxSize(.4, .4, 1), _ -> false, _ -> false);
		var first = HitboxManager.create(template, level, owner.position(), 10);
		var second = HitboxManager.create(template, level, owner.position(), 10);
		first.setSource(owner);
		second.setSource(owner);
		try (var active = AnimationHitboxRuntime.bind(playback, first, "right_item", null, LcTransform.identity(), 0, .3);
		     var waiting = AnimationHitboxRuntime.bind(playback, second, "right_item", null, LcTransform.identity(), .3, .6)) {
			var packets = new ArrayList<CustomPacketPayload>();
			var observer = new HitboxDebugSync(level.dimension());
			observer.sync(level, hitbox -> hitbox.source() == owner, packets::add);
			require(packets.isEmpty() && !first.isPublished() && !second.isPublished(), "首次结算前不发布半成品");
			HitboxManager.tick(level);
			observer.sync(level, hitbox -> hitbox.source() == owner, packets::add);
			require(packets.size() == 4, "补发两组绑定及状态");
			require(packets.get(1) instanceof HitboxBindingPayload binding && binding.dimension().equals(level.dimension())
					&& binding.id() == first.id() && binding.animationId().equals(playback.id()), "第一个框的维度与绑定");
			require(packets.get(0) instanceof HitboxCreatePayload create && create.dimension().equals(level.dimension())
					&& create.snapshot().id() == first.id() && create.snapshot().active(), "第一个框已激活");
			require(packets.get(3) instanceof HitboxBindingPayload binding && binding.id() == second.id() && binding.startSeconds() == .3, "第二个框的窗口");
			require(packets.get(2) instanceof HitboxCreatePayload create && create.snapshot().id() == second.id() && !create.snapshot().active(), "第二个框未激活");
			packets.clear();
			observer.sync(level, hitbox -> hitbox.source() == owner, packets::add);
			require(packets.isEmpty(), "无变化的绑定不重复发送");
			packets.clear();
			observer.sync(level, _ -> false, packets::add);
			require(packets.equals(List.of(new HitboxRemovePayload(level.dimension(), first.id()),
					new HitboxRemovePayload(level.dimension(), second.id()))), "退出追踪按维度逐框移除");
		} finally {
			playback.stop();
		}
		var remaining = new ArrayList<CustomPacketPayload>();
		new HitboxDebugSync(level.dimension()).sync(level, hitbox -> hitbox.source() == owner, remaining::add);
		require(remaining.isEmpty(), "关闭后没有残余绑定");
		context.metrics().record(VERIFIED, checks);
		return BenchStepResult.COMPLETE;
	}

	private void require(boolean passed, String detail) {
		if (!passed) {
			throw new AssertionError(detail);
		}
		checks++;
	}

	@Override
	public void verify(BenchServerContext context) {
		if (checks != 9) {
			throw new AssertionError("命中框追踪断言数量异常：" + checks);
		}
	}

	@Override
	public void teardown(BenchServerContext context) {
	}
}
