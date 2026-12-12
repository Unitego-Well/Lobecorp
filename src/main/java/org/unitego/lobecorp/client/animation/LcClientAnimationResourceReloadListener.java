package org.unitego.lobecorp.client.animation;

import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.BakedModelCache;
import com.geckolib.cache.GeckoLibResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import java.util.LinkedHashMap;
import com.geckolib.cache.animation.BakedAnimations;
import net.minecraft.resources.Identifier;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/// 在 GeckoLib 发布新烘焙缓存后建立本地动画只读索引。
///
/// 只处理 CPU 目录和 LC 自有资源语义；不创建 GPU 资源，不预播放实例动画。
public class LcClientAnimationResourceReloadListener implements PreparableReloadListener {
	@Override
	public CompletableFuture<Void> reload(SharedState currentReload, Executor taskExecutor,
	                                      PreparationBarrier preparationBarrier, Executor reloadExecutor) {
		var manager = currentReload.resourceManager();
		var revision = LcClientAnimationResources.beginGeneration();

		// GeckoLib 在前序 listener 的 apply 阶段才替换全局缓存，准备必须等该应用完成。
		return preparationBarrier.wait(CompletableFuture.<Void>completedFuture(null))
				.thenCompose(_ -> CompletableFuture.supplyAsync(() -> {
					var models = GeckoLibResources.getBakedModels();
					var animations = GeckoLibResources.getBakedAnimations();
					try {
						return new Prepared(revision, models, animations,
								LcClientAnimationResourceIndex.prepare(manager, revision, models, animations));
					} catch (RuntimeException exception) {
						Lobecorp.LOGGER.error("Client animation resource preparation failed; previous read-only index retained", exception);
						return new Prepared(revision, models, animations, null);
					}
				}, taskExecutor))
				.thenAcceptAsync(this::publish, reloadExecutor);
	}

	private void publish(Prepared prepared) {
		if (prepared.revision() != LcClientAnimationResources.latestRequestedRevision()) {
			return;
		}

		if (prepared.index() == null || !LcClientAnimationResources.install(prepared.index())) {
			return;
		}

		var mirrored = new LinkedHashMap<Identifier, BakedAnimations>();
		for (var reference : LcAnimationDefinitions.mirrored()) {
			try {
				var content = LcClientAnimationResources.localContent(reference);
				if (content == null) {
					continue;
				}
				var animations = LcClientAnimationResources.prepareContent(content).animations();
				if (animations != null) {
					mirrored.put(content.animationId(), animations);
				}
			} catch (RuntimeException exception) {
				Lobecorp.LOGGER.warn("Failed to install local mirrored animation {}", reference.id(), exception);
			}
		}
		LcGeckoResources.installAnimations(mirrored);
		LcClientAnimationResources.adoptAnimations(GeckoLibResources.getBakedAnimations());
		LcClientAnimations.resourcesReloaded();
		if (prepared.index().failureCount() > 0) {
			Lobecorp.LOGGER.warn("Client animation resource preparation finished with {} failures: {}",
					prepared.index().failureCount(), prepared.index().failures());
		}
	}

	private record Prepared(long revision, BakedModelCache models, BakedAnimationCache animations,
	                        @Nullable LcClientAnimationResourceIndex index) {
	}
}
