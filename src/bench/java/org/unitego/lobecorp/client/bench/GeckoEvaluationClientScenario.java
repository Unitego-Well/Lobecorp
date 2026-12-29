package org.unitego.lobecorp.client.bench;

import com.zhongbai233.bench.api.neoforge.client.BenchClientContext;
import com.zhongbai233.bench.api.neoforge.client.BenchClientScenario;
import com.zhongbai233.bench.api.neoforge.client.BenchClientStepResult;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.bench.GeckoEvaluationFixtures;
import org.unitego.lobecorp.animation.bench.GeckoNativeEvaluationProbe;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationSampler;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;
import org.unitego.seedoflight.api.transform.LcTransform;

public class GeckoEvaluationClientScenario implements BenchClientScenario {
	private GeckoEvaluationFixtures.ServerReport server;
	private int fixtureIndex;
	private final Map<String, Map<String, double[]>> expected = new LinkedHashMap<>();
	private final Map<String, Double> maxima = new LinkedHashMap<>();
	private final Map<String, Integer> compared = new LinkedHashMap<>();
	private final List<String> failures = new ArrayList<>();

	@Override
	public void setup(BenchClientContext context) throws Exception {
		server = GeckoEvaluationFixtures.JSON.fromJson(Files.readString(GeckoEvaluationFixtures.evidence("server.json")),
				GeckoEvaluationFixtures.ServerReport.class);
		if (!server.distribution().equals("DEDICATED_SERVER")) {
			throw new AssertionError("Expected dedicated server evidence");
		}
		for (var sample : server.samples()) {
			expected.put(sample.fixture() + "|" + sample.time() + "|" + sample.method(), sample.pose());
		}
	}

	@Override
	public BenchClientStepResult stabilize(BenchClientContext context) {
		return Minecraft.getInstance().player == null ? BenchClientStepResult.CONTINUE : BenchClientStepResult.COMPLETE;
	}

	@Override
	public BenchClientStepResult warmup(BenchClientContext context) {
		return BenchClientStepResult.COMPLETE;
	}

	@Override
	public BenchClientStepResult measure(BenchClientContext context) throws Exception {
		if (fixtureIndex == server.fixtures().size()) {
			GeckoEvaluationFixtures.save("client.json", Map.of("compared", compared, "maxErrors", maxima,
					"failures", failures, "serverCapabilities", server.capabilities(), "fixtures", fixtureIndex));
			return BenchClientStepResult.COMPLETE;
		}
		var fixture = server.fixtures().get(fixtureIndex++);
		var resourceId = Lobecorp.id("bench/gecko/" + fixtureIndex);
		var content = LcAnimationContent.of(resourceId, resourceId, fixture.model(), fixture.animation());
		var skeleton = LcSkeleton.parse(fixture.model());
		var player = Minecraft.getInstance().player;
		if (player == null) {
			throw new IllegalStateException("GeckoLib 客户端对照采样需要已加载的本地玩家");
		}
		for (double time : fixture.times()) {
			var snapshot = new LcAnimationSnapshot(UUID.randomUUID(), player.getId(),
					resourceId, content, fixture.clip(), time, 1, false, false, LcSkeletalPose.empty(),
					GeckoEvaluationFixtures.PARAMETERS, LcTransform.identity(), null, Set.of(),
					LcPlayerAnimationPolicy.fullOverride(), 0, 0, 0, 0,
					LcAnimationTermination.NONE, LcSkeletalPose.empty(), false, 0, Set.of(), false);
			var sampled = LcPlayerAnimationSampler.sample(snapshot, time, player,
					new AvatarRenderState(), .5f);
			var actual = GeckoEvaluationFixtures.flatten(sampled, skeleton);
			compare("native-client", fixture.id(), time, actual, GeckoEvaluationFixtures.flatten(
					GeckoNativeEvaluationProbe.sample(fixture, time), skeleton));
			for (String method : List.of("point-adapter", "existing-server", "native-server")) {
				var reference = expected.get(fixture.id() + "|" + time + "|" + method);
				if (reference != null) {
					compare(method, fixture.id(), time, actual, reference);
				}
			}
		}
		return BenchClientStepResult.CONTINUE;
	}

	private void compare(String method, String fixture, double time, Map<String, double[]> actual,
	                     Map<String, double[]> reference) {
		double error = GeckoEvaluationFixtures.error(reference, actual);
		maxima.merge(method, error, Math::max);
		compared.merge(method, 1, Integer::sum);
		if (error > GeckoEvaluationFixtures.TOLERANCE && failures.size() < 100) {
			failures.add(method + " " + fixture + " time=" + time + " error=" + error);
		}
	}

	@Override
	public void verify(BenchClientContext context) {
		if (compared.getOrDefault("point-adapter", 0) < 100) {
			throw new AssertionError("Comparison did not complete");
		}
		if (maxima.values().stream().anyMatch(error -> error > GeckoEvaluationFixtures.TOLERANCE)) {
			throw new AssertionError("Bone evaluation mismatch: " + maxima);
		}
		Lobecorp.LOGGER.info("Gecko evaluation client: counts={}, errors={}", compared, maxima);
	}

	@Override
	public void teardown(BenchClientContext context) {
	}
}
