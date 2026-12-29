package org.unitego.lobecorp.client.hud.boss;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;
import org.unitego.seedoflight.api.client.hud.TextHudRenderer;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IWailaConfig;
import snownee.jade.api.config.IWailaConfig.BossBarOverlapMode;
import snownee.jade.api.ui.Rect2f;

@WailaPlugin
public class QueenJadePlugin implements IWailaPlugin {
	@Override
	public void registerClient(IWailaClientRegistration registration) {
		new Client().register(registration);
	}

	/// 使用布局后的子组件范围，居中文字含阴影，避开标题与血条两侧的空白。
	static boolean intersects(Rect2f tooltip, float x, float y, float width, float height) {
		return tooltip.getX() < x + width && tooltip.getRight() > x
				&& tooltip.getY() < y + height && tooltip.getBottom() > y;
	}

	static float pushDown(float bottom, float height, int screenHeight) {
		float target = (float) Math.ceil(bottom) + 2;
		return target + height <= screenHeight ? target : -1;
	}

	private static class Client {
		private @Nullable GuiGraphicsExtractor frame;
		private @Nullable Runnable deferred;
		private @Nullable Rect2f moved;
		private float originalY;

		void register(IWailaClientRegistration registration) {
			QueenBossBarHud.INSTANCE.overlay = this::draw;
			registration.addBeforeRenderCallback((box, animation, graphics, accessor) -> before(graphics, animation.rect));
			registration.addAfterRenderCallback((box, animation, graphics, accessor) -> {
				if (frame == graphics && deferred != null && overlapBottom(animation.rect) > 0) {
					deferred = null;
				}
				restore();
			});
			NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::finish);
		}

		private void draw(GuiGraphicsExtractor graphics, Runnable drawBar) {
			frame = graphics;
			// Jade 在 GUI 各层之后绘制。仅隐藏血条模式需要等待实际绘制的提示框。
			if (IWailaConfig.get().general().getBossBarOverlapMode() == BossBarOverlapMode.HIDE_BOSS_BAR) {
				deferred = drawBar;
			} else {
				drawBar.run();
			}
		}

		private boolean before(GuiGraphicsExtractor graphics, Rect2f tooltip) {
			if (graphics != frame) return false;

			var mode = IWailaConfig.get().general().getBossBarOverlapMode();
			if (mode == BossBarOverlapMode.NO_OPERATION || mode == BossBarOverlapMode.HIDE_BOSS_BAR) return false;

			float bottom = overlapBottom(tooltip);
			if (bottom <= 0) return false;
			if (mode == BossBarOverlapMode.HIDE_TOOLTIP) return true;

			float target = pushDown(bottom, tooltip.getHeight(), graphics.guiHeight());
			if (target < 0) return true;

			moved = tooltip;
			originalY = tooltip.getY();
			tooltip.setY(target);
			return false;
		}

		private float overlapBottom(Rect2f tooltip) {
			boolean overlap = false;
			float bottom = 0;
			for (var child : QueenBossBarHud.INSTANCE.getChildren()) {
				if (!child.isVisible() || child.getWidth() <= 0 || child.getHeight() <= 0) continue;
				boolean text = child instanceof TextHudRenderer;
				float left = text ? child.getX() - child.getWidth() / 2 : child.getX();
				float shadow = text ? 1 : 0;
				float height = child.getHeight() + shadow;
				overlap |= intersects(tooltip, left, child.getY(), child.getWidth() + shadow, height);
				bottom = Math.max(bottom, child.getY() + height);
			}
			return overlap ? bottom : 0;
		}

		private void restore() {
			if (moved != null) {
				moved.setY(originalY);
				moved = null;
			}
		}

		private void finish(RenderGuiEvent.Post event) {
			// 后续回调可能取消 Jade 渲染，不能让临时偏移成为下一帧的动画起点。
			restore();
			var pending = deferred;
			deferred = null;
			boolean current = frame == event.getGuiGraphics();
			frame = null;
			if (current && pending != null) {
				pending.run();
			}
		}
	}
}
