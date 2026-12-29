package org.unitego.lobecorp.client.horde;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.seedoflight.api.client.horde.HordeVisualDefinition;

/// 只推进公共模型与基础图集；真实世界的 Iris 布局由世界渲染阶段准备。
public class HordeResourcePrewarm implements PreparableReloadListener {
	/// 总等待上限为30秒；单次驱动上传不可抢占，步骤预算由 Renderer 自身控制。
	private static final long TIMEOUT_NS = TimeUnit.SECONDS.toNanos(30);
	private final Supplier<List<HordeVisualDefinition>> visuals;

	public HordeResourcePrewarm(Supplier<List<HordeVisualDefinition>> visuals) {
		this.visuals = visuals;
	}

	@Override
	public CompletableFuture<Void> reload(SharedState currentReload, Executor taskExecutor,
	                                      PreparationBarrier preparationBarrier, Executor reloadExecutor) {
		return preparationBarrier.wait((Void) null).thenComposeAsync(_ -> {
			var completion = new CompletableFuture<Void>();
			try {
				HordeClient.ensureResourceGeneration();
				var definitions = List.copyOf(visuals.get());
				if (definitions.isEmpty()) {
					completion.complete(null);
					return completion;
				}

				definitions.forEach(HordeGpuRenderer::requestResources);
				advance(definitions, reloadExecutor, completion, System.nanoTime());
			} catch (Exception exception) {
				fail(completion, exception);
			}
			return completion;
		}, reloadExecutor);
	}

	private static void advance(List<HordeVisualDefinition> definitions, Executor executor,
	                            CompletableFuture<Void> completion, long started) {
		try {
			HordeGpuRenderer.prepareResources();
			if (definitions.stream().allMatch(HordeGpuRenderer::prewarmFinished)) {
				completion.complete(null);
				return;
			}

			if (System.nanoTime() - started >= TIMEOUT_NS) {
				Lobecorp.LOGGER.warn("Horde menu prewarm timed out before shared geometry was ready; continuing to load the menu");
				completion.complete(null);
				return;
			}

			// 延迟投递避免执行器内联时递归或连续占用渲染线程；不阻塞等待 CPU 采样。
			CompletableFuture.runAsync(() -> advance(definitions, executor, completion, started),
							CompletableFuture.delayedExecutor(1, TimeUnit.MILLISECONDS, executor))
					.exceptionally(exception -> {
						fail(completion, exception);
						return null;
					});
		} catch (Exception exception) {
			fail(completion, exception);
		}
	}

	private static void fail(CompletableFuture<Void> completion, Throwable exception) {
		Lobecorp.LOGGER.error("Failed to prewarm shared horde menu resources; continuing to load the menu", exception);
		completion.complete(null);
	}
}
