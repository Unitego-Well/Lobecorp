package org.unitego.lobecorp.registry.bench;

import com.zhongbai233.bench.api.BenchApiVersion;
import com.zhongbai233.bench.api.BenchCompatibility;
import com.zhongbai233.bench.api.ScenarioDescriptor;
import com.zhongbai233.bench.api.neoforge.client.BenchClientProvider;
import com.zhongbai233.bench.api.neoforge.client.BenchClientRegistrar;
import com.zhongbai233.bench.api.neoforge.client.BenchClientScenarioFactory;
import com.zhongbai233.bench.api.neoforge.server.BenchServerProvider;
import com.zhongbai233.bench.api.neoforge.server.BenchServerRegistrar;
import com.zhongbai233.bench.api.neoforge.server.BenchServerScenarioFactory;
import org.unitego.lobecorp.animation.bench.GeckoEvaluationFixtures;
import org.unitego.lobecorp.client.bench.*;
import org.unitego.lobecorp.client.window.QueenWindowScenario;
import org.unitego.lobecorp.config.bench.LobecorpBenchConfig;
import org.unitego.lobecorp.world.entity.bench.AnimationAlignmentScenario;
import org.unitego.lobecorp.world.entity.bench.AnimationTrackingScenario;
import org.unitego.lobecorp.world.entity.bench.DynamicWeaponScenario;
import org.unitego.lobecorp.world.entity.bench.GeckoEvaluationScenario;
import org.unitego.lobecorp.world.entity.bench.NativeHandCombatScenario;
import org.unitego.lobecorp.world.entity.bench.SoulOverflowScenario;
import org.unitego.lobecorp.world.entity.bench.SolemnFireScenario;
import org.unitego.lobecorp.world.entity.bench.WeaponRecoveryScenario;
import org.unitego.lobecorp.world.entity.bench.SweeperAiScenario;
import org.unitego.lobecorp.world.entity.bench.WeaponVirtualEntityScenario;

import java.time.Duration;
import java.util.Set;

public class LobecorpBenchProvider implements BenchServerProvider, BenchClientProvider {
	private static void bindServer(BenchServerRegistrar registrar) {
		registrar.register(new ScenarioDescriptor(NativeHandCombatScenario.ID, "原版主副手战斗",
				Set.of("server", "weapon"), Duration.ofMinutes(2)), _ -> new NativeHandCombatScenario());
		registrar.register(new ScenarioDescriptor(WeaponRecoveryScenario.ID, "武器普通后摇",
				Set.of("server", "weapon"), Duration.ofMinutes(2)), _ -> new WeaponRecoveryScenario());
		registrar.register(new ScenarioDescriptor(SolemnFireScenario.ID, "圣宣单持与双持射击",
				Set.of("server", "animation", "weapon"), Duration.ofMinutes(2)), _ -> new SolemnFireScenario());
		registrar.register(new ScenarioDescriptor(AnimationTrackingScenario.ID, "动画命中框追踪补发",
				Set.of("server", "animation"), Duration.ofMinutes(2)), _ -> new AnimationTrackingScenario());
		registrar.register(new ScenarioDescriptor(SoulOverflowScenario.ID, "灵魂溢出无头验收",
				Set.of("server", "damage", "soul"), Duration.ofMinutes(2)), _ -> new SoulOverflowScenario());
		registrar.register(new ScenarioDescriptor(AnimationAlignmentScenario.ID, "动画原生求值与坐标对齐",
				Set.of("server", "animation", "alignment"), Duration.ofMinutes(3)), _ -> new AnimationAlignmentScenario());
		registrar.register(new ScenarioDescriptor(GeckoEvaluationFixtures.ID, "Gecko服务端求值隔离验证",
				Set.of("server", "animation", "probe"), Duration.ofMinutes(3)), _ -> new GeckoEvaluationScenario());
		registrar.register(new ScenarioDescriptor(DynamicWeaponScenario.ID, "动态技能与悬钟无头验收",
				Set.of("server", "weapon", "dynamic-skill"), Duration.ofMinutes(3)), _ -> new DynamicWeaponScenario());
		registrar.register(new ScenarioDescriptor(WeaponVirtualEntityScenario.ID, "武器技能与虚拟实体无头验收",
				Set.of("server", "weapon", "virtual-entity"), Duration.ofMinutes(6)), _ -> new WeaponVirtualEntityScenario());
		registrar.register(new ScenarioDescriptor(LobecorpBenchConfig.SERVER_SCENARIO, "Sweeper AI workload",
				Set.of("server", "sweeper", "ai"), LobecorpBenchConfig.PHASE_TIMEOUT), _ -> new SweeperAiScenario());
	}

	private static void bindPhoton(BenchClientRegistrar registrar) {
		registrar.register(new ScenarioDescriptor(LobecorpBenchConfig.PHOTON_RIFT_SAMPLING_SCENARIO,
				"裂缝首放及采样开销", Set.of("client", "photon", "performance"), Duration.ofMinutes(3)), _ -> {
			if (System.getProperty("lobecorp.bench.riftSampling") == null) {
				throw new IllegalStateException("裂缝采样场景需要通过 rift_sampling_matrix.py 或 riftBenchCase 配置启动");
			}

			return new PhotonRiftSamplingScenario();
		});
		registrar.register(new ScenarioDescriptor(PhotonGlobalContractScenario.ID, "全局命名执行契约",
				Set.of("client", "photon", "contracts"), Duration.ofSeconds(600)), _ -> new PhotonGlobalContractScenario());
		registrar.register(new ScenarioDescriptor(PhotonBridgeContractScenario.ID, "标准MCP导出与关闭契约",
				Set.of("client", "photon", "bridge", "logic"), Duration.ofSeconds(600)), _ -> new PhotonBridgeContractScenario());
		registrar.register(new ScenarioDescriptor(PhotonLogicRegressionScenario.ID, "Photon独立逻辑回归",
				Set.of("client", "photon", "logic"), Duration.ofSeconds(360)), _ -> new PhotonLogicRegressionScenario());
		registrar.register(new ScenarioDescriptor(PhotonWorkspaceReviewScenario.ID, "工作区审查：自然排空、子池退休与文件导出",
				Set.of("client", "photon", "review", "lifecycle"), Duration.ofSeconds(240)), _ -> new PhotonWorkspaceReviewScenario());
		registrar.register(new ScenarioDescriptor(PhotonMigrationLaserScenario.ID, "迁移回归：45秒三次真实激光",
				Set.of("client", "photon", "migration", "laser"), Duration.ofSeconds(360)), _ -> new PhotonMigrationLaserScenario());
		registrar.register(new ScenarioDescriptor(PhotonHybridQueenScenario.ID, "混合：进入后25秒单女皇",
				Set.of("client", "photon", "hybrid", "entry"), Duration.ofSeconds(240)), _ -> new PhotonHybridQueenScenario());
		registrar.register(new ScenarioDescriptor(PhotonHybridLaserScenario.ID, "混合：45秒单女皇三次真实激光",
				Set.of("client", "photon", "hybrid", "laser"), Duration.ofSeconds(240)), _ -> new PhotonHybridLaserScenario());
		registrar.register(new ScenarioDescriptor(PhotonHybridBlankScenario.ID, "混合：45秒空白，含前25秒基线",
				Set.of("client", "photon", "hybrid", "blank"), Duration.ofSeconds(240)), _ -> new PhotonHybridBlankScenario());
		registrar.register(new ScenarioDescriptor(PhotonQueenEntryScenario.ID, "进入世界首帧起25秒，第5秒添加静止女皇，无施法无靶",
				Set.of("client", "photon", "queen", "entry"), Duration.ofSeconds(180)), _ -> new PhotonQueenEntryScenario());
		registrar.register(new ScenarioDescriptor(PhotonEntryBlankScenario.ID, "进入世界首帧起25秒空白对照，不添加女皇",
				Set.of("client", "photon", "blank", "entry"), Duration.ofSeconds(180)), _ -> new PhotonEntryBlankScenario());
		registrar.register(new ScenarioDescriptor(LobecorpBenchConfig.PHOTON_REPEAT_PERFORMANCE_SCENARIO,
				"三次特效，开始间隔五秒，共用四十秒窗口，无截图", Set.of("client", "photon", "repeat", "performance"),
				Duration.ofSeconds(300)), _ -> new PhotonRepeatedEffectScenario());
		for (var variant : PhotonRunMatrixCapture.Variant.values()) {
			registrar.register(new ScenarioDescriptor(variant.id(), "轻量 Run 矩阵", Set.of("client", "photon", "run"),
					Duration.ofSeconds(180)), _ -> new PhotonRunControlScenario(variant));
		}

		for (var variant : PhotonQuietMatrixCapture.Variant.values()) {
			registrar.register(new ScenarioDescriptor(variant.id(), "安静对照：" + variant.label(), Set.of("client", "photon", "quiet"),
					Duration.ofSeconds(600)), _ -> new PhotonQuietControlScenario(variant));
		}

		registrar.register(new ScenarioDescriptor(PhotonQuietMatrixCapture.VISUAL_ID, "安静诊断：真实激光与十五组成件视觉",
				Set.of("client", "photon", "quiet", "visual"), Duration.ofSeconds(600)), _ -> new PhotonQuietVisualScenario());
	}

	private static void bindClient(BenchClientRegistrar registrar) {
		registrar.register(new ScenarioDescriptor(QueenWindowScenario.ID, "双女皇副窗口台词",
				Set.of("client", "queen", "render"), Duration.ofMinutes(3)), _ -> new QueenWindowScenario());
		registrar.register(new ScenarioDescriptor(GeckoEvaluationFixtures.ID, "Gecko两端骨骼数值对照",
				Set.of("client", "animation", "probe"), Duration.ofMinutes(3)), _ -> new GeckoEvaluationClientScenario());
		registrar.register(new ScenarioDescriptor(MidnightCleanupComparisonScenario.ID, "深夜清扫完整事件及等量清道夫对照",
				Set.of("client", "horde", "performance"), Duration.ofMinutes(8)), _ -> new MidnightCleanupComparisonScenario());
		registrar.register(new ScenarioDescriptor(HordeCameraDiagnosticScenario.ID, "开幕右摆帧耗时诊断",
				Set.of("client", "horde", "camera", "diagnostic"), Duration.ofMinutes(6)), _ -> new HordeCameraDiagnosticScenario());
		registrar.register(new ScenarioDescriptor(
						LobecorpBenchConfig.CLIENT_SCENARIO, "Sweeper renderer workload",
						Set.of("client", "sweeper", "render"), LobecorpBenchConfig.PHASE_TIMEOUT),
				_ -> new SweeperRenderScenario());

		registrar.register(new ScenarioDescriptor(HordeEncounterPerformanceScenario.ID,
				"Formal midnight cleanup performance", Set.of("client", "horde", "performance"),
				HordeEncounterPerformanceScenario.TIMEOUT), _ -> new HordeEncounterPerformanceScenario());

		registrar.register(new ScenarioDescriptor(
						HordeTideAcceptanceScenario.ID, "Seven-part tide visual acceptance capture",
						Set.of("client", "horde", "visual", "acceptance"), HordeTideAcceptanceScenario.PHASE_TIMEOUT),
				_ -> new HordeTideAcceptanceScenario());
		registrar.register(new ScenarioDescriptor(
						LobecorpBenchConfig.CORPSE_SCENARIO, "Static corpse renderer workload",
						Set.of("client", "corpse", "render"), LobecorpBenchConfig.PHASE_TIMEOUT),
				_ -> new CorpseRenderScenario());
		registrar.register(new ScenarioDescriptor(
						LobecorpBenchConfig.SWEEPER30_AI_SCENARIO, "Server sweepers with AI render workload",
						Set.of("client", "sweeper", "server", "ai", "render"), LobecorpBenchConfig.PHASE_TIMEOUT),
				_ -> new Sweeper30RenderScenario(false));
		registrar.register(new ScenarioDescriptor(
						LobecorpBenchConfig.SWEEPER30_NOAI_SCENARIO, "Server sweepers without AI render workload",
						Set.of("client", "sweeper", "server", "noai", "render"), LobecorpBenchConfig.PHASE_TIMEOUT),
				_ -> new Sweeper30RenderScenario(true));
		registrar.register(new ScenarioDescriptor(
						LobecorpBenchConfig.CORPSE_RANDOM100_SCENARIO, "Random mob corpse render workload",
						Set.of("client", "corpse", "random", "render"), LobecorpBenchConfig.PHASE_TIMEOUT),
				_ -> new RandomCorpseRenderScenario());
	}

	@Override
	public String id() {
		return LobecorpBenchConfig.PROVIDER_ID;
	}

	@Override
	public BenchCompatibility compatibility() {
		return BenchApiVersion.currentCompatibility();
	}

	@Override
	public void registerServer(BenchServerRegistrar registrar) {
		var catalog = new BenchScenarioCatalog<BenchServerScenarioFactory>("server", registrar::register);
		bindServer(catalog::bind);
		catalog.publish();
	}

	@Override
	public void registerClient(BenchClientRegistrar registrar) {
		var catalog = new BenchScenarioCatalog<BenchClientScenarioFactory>("client", registrar::register);
		bindClient(catalog::bind);
		bindPhoton(catalog::bind);
		catalog.publish();
	}
}
