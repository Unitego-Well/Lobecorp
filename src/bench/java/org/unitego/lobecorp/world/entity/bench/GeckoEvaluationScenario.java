package org.unitego.lobecorp.world.entity.bench;

import com.zhongbai233.bench.api.neoforge.server.BenchServerContext;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenario;
import com.zhongbai233.bench.api.neoforge.server.BenchStepResult;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.bench.GeckoEvaluationFixtures;
import org.unitego.lobecorp.animation.bench.GeckoNativeEvaluationProbe;
import org.unitego.lobecorp.animation.bench.GeckoPointEvaluationProbe;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip;
import org.unitego.seedoflight.api.animation.pose.LcSkeleton;

public class GeckoEvaluationScenario implements BenchServerScenario {
	private int samples;

	@Override
	public void setup(BenchServerContext context) throws Exception {
		if (FMLEnvironment.getDist() != Dist.DEDICATED_SERVER) {
			throw new AssertionError("Must run on a dedicated server");
		}
		var capabilities = new LinkedHashMap<String, String>();
		for (String name : new String[]{"com.geckolib.animation.state.AnimationPoint",
				"com.geckolib.animation.state.ControllerState", "com.geckolib.renderer.base.GeoRenderState",
				"com.geckolib.cache.model.GeoBone", "com.geckolib.animation.state.BoneSnapshot",
				"com.geckolib.animation.AnimationProcessor"}) {
			try {
				Class.forName(name);
				capabilities.put(name, "loaded");
			} catch (LinkageError | RuntimeException exception) {
				capabilities.put(name, exception.toString());
			}
		}
		var fixtures = GeckoEvaluationFixtures.load();
		boolean nativeAvailable;
		try {
			GeckoNativeEvaluationProbe.sample(fixtures.getFirst(), .125);
			nativeAvailable = true;
			capabilities.put("native-evaluation", "passed");
		} catch (LinkageError | RuntimeException exception) {
			nativeAvailable = false;
			capabilities.put("native-evaluation", exception.toString());
		}
		var output = new ArrayList<GeckoEvaluationFixtures.Sample>();
		for (var fixture : fixtures) {
			var skeleton = LcSkeleton.parse(fixture.model());
			var current = LcAnimationClip.parse(fixture.animation(), fixture.clip());
			for (double seconds : fixture.times()) {
				var adapted = GeckoPointEvaluationProbe.sample(fixture, seconds);
				output.add(new GeckoEvaluationFixtures.Sample(fixture.id(), seconds, "point-adapter",
						GeckoEvaluationFixtures.flatten(adapted, skeleton)));
				double time = current.looping() && current.durationSeconds() > 0
						? seconds % current.durationSeconds() : Math.min(seconds, current.durationSeconds());
				output.add(new GeckoEvaluationFixtures.Sample(fixture.id(), seconds, "existing-server",
						GeckoEvaluationFixtures.flatten(current.sample(time, GeckoEvaluationFixtures.queries(time)), skeleton)));
				if (nativeAvailable) {
					output.add(new GeckoEvaluationFixtures.Sample(fixture.id(), seconds, "native-server",
							GeckoEvaluationFixtures.flatten(GeckoNativeEvaluationProbe.sample(fixture, seconds), skeleton)));
				}
				samples++;
			}
		}
		try {
			capabilities.put("default-render-partial-tick", Float.toString(GeckoNativeEvaluationProbe.defaultPartialTick()));
		} catch (LinkageError | RuntimeException exception) {
			capabilities.put("default-render-partial-tick", causes(exception));
		}
		try {
			capabilities.put("supplied-render-partial-tick", Float.toString(GeckoNativeEvaluationProbe.suppliedPartialTick()));
		} catch (LinkageError | RuntimeException exception) {
			capabilities.put("supplied-render-partial-tick", exception.toString());
		}
		GeckoEvaluationFixtures.save("server.json", new GeckoEvaluationFixtures.ServerReport(
				FMLEnvironment.getDist().name(), capabilities, fixtures, output));
		Lobecorp.LOGGER.info("Gecko evaluation server: {} sample times; capabilities={}", samples, capabilities);
	}

	private static String causes(Throwable failure) {
		var causes = new ArrayList<String>();
		for (var current = failure; current != null && causes.size() < 8; current = current.getCause()) {
			causes.add(current.toString());
		}
		return String.join(" -> ", causes);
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
		return BenchStepResult.COMPLETE;
	}

	@Override
	public void verify(BenchServerContext context) {
		if (samples < 100) {
			throw new AssertionError("Incomplete sample set");
		}
	}

	@Override
	public void teardown(BenchServerContext context) {
	}
}
