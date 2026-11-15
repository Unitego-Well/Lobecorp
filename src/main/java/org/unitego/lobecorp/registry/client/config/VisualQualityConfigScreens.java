package org.unitego.lobecorp.registry.client.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.util.resource.AnimationDataPackProjection;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class VisualQualityConfigScreens {
	public static void register() {
		ModList.get().getModContainerById(Lobecorp.NAMESPACE).orElseThrow()
				.registerExtensionPoint(IConfigScreenFactory.class, EntryScreen::new);
	}

	private static final class EntryScreen extends Screen {
		private final ModContainer mod;
		private final Screen parent;

		private EntryScreen(ModContainer mod, Screen parent) {
			super(Component.literal("Lobecorp"));
			this.mod = mod;
			this.parent = parent;
		}

		@Override
		protected void init() {
			var client = Minecraft.getInstance();
			addRenderableWidget(Button.builder(Component.translatable("options.title"),
							button -> client.setScreen(new ConfigurationScreen(mod, this)))
					.bounds(width / 2 - 100, height / 2 - 34, 200, 20).build());
			addRenderableWidget(Button.builder(Component.literal("强制同步模型与动画"), button -> {
				button.active = false;
				var preparation = CompletableFuture.supplyAsync(() -> {
					try {
						return AnimationDataPackProjection.prepare(client.gameDirectory.toPath());
					} catch (IOException exception) {
						throw new CompletionException(exception);
					}
				});
				client.setOverlay(new LoadingOverlay(client, new ReloadInstance() {
					@Override
					public CompletableFuture<?> done() {
						return preparation;
					}

					@Override
					public float getActualProgress() {
						return preparation.isDone() ? 1 : 0;
					}
				}, failure -> {
					client.setOverlay(null);
					if (failure.isPresent()) {
						showFailure(client, failure.get());
						return;
					}
					var previous = AnimationDataPackProjection.replace(preparation.join());
					client.reloadResourcePacks().whenComplete((ignored, reloadFailure) -> client.execute(() -> {
						button.active = true;
						if (reloadFailure != null) {
							AnimationDataPackProjection.replace(previous);
							showFailure(client, reloadFailure);
						}
					}));
				}, true));
			}).bounds(width / 2 - 100, height / 2 - 10, 200, 20).build());
			addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
					.bounds(width / 2 - 100, height / 2 + 14, 200, 20).build());
		}

		private void showFailure(Minecraft client, Throwable failure) {
			client.setScreen(new net.minecraft.client.gui.screens.AlertScreen(() -> client.setScreen(this),
					Component.literal("模型与动画同步失败"), Component.literal(failure.toString())));
		}

		@Override
		public void onClose() {
			Minecraft.getInstance().setScreen(parent);
		}
	}
}
