package org.unitego.lobecorp.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.gui.GuiLayer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.hud.host.HudFrame;
import org.unitego.lobecorp.client.hud.host.HudSession;
import org.unitego.lobecorp.client.hud.host.HudSessionTracker;
import org.unitego.lobecorp.client.hud.host.IHudHost;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/// 按 `Identifier` 统一管理 HUD 宿主、显隐和会话清理；不包含具体 HUD 业务。
///
/// 绘制时机与层序由 NeoForge 的 GuiLayer/事件回调决定，本类不创建额外绘制循环。
@NullMarked
public final class HudLayerManager {
	public static final HudLayerManager INSTANCE = new HudLayerManager();
	private final Map<Identifier, Entry> entries = new LinkedHashMap<>();
	private final HudSessionTracker session = new HudSessionTracker();

	private HudLayerManager() {
	}

	/// 按 `Identifier` 注册宿主工厂与独立可见条件；重复 ID 明确拒绝。
	public void register(Identifier id, BooleanSupplier visible, Supplier<? extends IHudHost> factory) {
		register(id, visible, factory, () -> {
		});
	}

	/// 注册宿主工厂、显隐条件与会话清理回调；清理回调在明确清理和真实会话切换时执行。
	///
	/// 清理回调独立于宿主是否创建；临时隐藏只停止提交，不触发业务状态清理。
	public void register(Identifier id, BooleanSupplier visible, Supplier<? extends IHudHost> factory,
	                     Runnable clearAction) {
		Objects.requireNonNull(id);
		Objects.requireNonNull(visible);
		Objects.requireNonNull(factory);
		Objects.requireNonNull(clearAction);
		if (entries.putIfAbsent(id, new Entry(visible, factory, clearAction)) != null) {
			throw new IllegalArgumentException("HUD 已注册：" + id);
		}
	}

	/// 提供薄图层适配，显隐与会话清理仍使用同一登记项。
	public GuiLayer layer(Identifier id) {
		requireEntry(id);
		return (graphics, deltaTracker) -> render(id, graphics, deltaTracker);
	}

	/// 返回是否已注册该 ID。
	public boolean contains(Identifier id) {
		return entries.containsKey(id);
	}

	/// 按当前 `Minecraft` 的关卡与玩家对象身份同步会话；业务状态变更前调用。
	public void synchronizeSession() {
		var minecraft = Minecraft.getInstance();
		synchronizeSession(new HudSession(minecraft.level, minecraft.player));
	}

	/// 在 NeoForge 图层回调中提取对应 HUD；首次调用先创建并初始化宿主。
	public void render(Identifier id, GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		var minecraft = Minecraft.getInstance();
		var frame = new HudFrame(graphics, deltaTracker, minecraft.level, minecraft.player,
				graphics.guiWidth(), graphics.guiHeight());
		render(id, frame);
	}

	/// 在已构造的当帧上下文中提取对应 HUD。
	public void render(Identifier id, HudFrame frame) {
		renderForSession(id, frame, frame.session());
	}

	/// 使用显式会话身份提取；调用方负责保证会话与当帧快照一致。
	public void renderForSession(Identifier id, HudFrame frame, HudSession nextSession) {
		synchronizeSession(nextSession);

		if (session.unavailable()) {
			return;
		}

		var entry = requireEntry(id);
		try {
			if (entry.temporarilyHidden || !entry.visible.getAsBoolean()) {
				return;
			}
			ensureHost(entry, frame.screenWidth(), frame.screenHeight());
			Objects.requireNonNull(entry.host).render(frame);
		} catch (RuntimeException failure) {
			entry.clear();
			entry.temporarilyHidden = true;
			Lobecorp.LOGGER.warn("HUD update failed; layer temporarily disabled: {}", id, failure);
		}
	}

	private void synchronizeSession(HudSession nextSession) {
		if (!session.update(nextSession)) {
			return;
		}
		try {
			releaseAll();
		} finally {
			resetTemporaryState();
		}
	}

	/// 暂隐是当前会话状态；只停止提交，不释放宿主，换会话或清理时复位。
	public void setTemporarilyHidden(Identifier id, boolean hidden) {
		requireEntry(id).temporarilyHidden = hidden;
	}

	/// 释放单个宿主但保留注册信息；重复调用安全。
	public void clear(Identifier id) {
		var entry = entries.get(id);
		if (entry != null) {
			entry.clear();
		}
	}

	/// 释放全部宿主但保留注册定义；暂隐状态随当前会话一并复位。
	public void clear() {
		try {
			releaseAll();
		} finally {
			resetTemporaryState();
			session.clear();
		}
	}

	private Entry requireEntry(Identifier id) {
		var entry = entries.get(id);
		if (entry == null) {
			throw new IllegalArgumentException("HUD 未注册：" + id);
		}

		return entry;
	}

	private void ensureHost(Entry entry, int screenWidth, int screenHeight) {
		if (entry.host != null) {
			entry.host.ensureInitialized(screenWidth, screenHeight);
			return;
		}
		var created = Objects.requireNonNull(entry.factory.get(), "HUD 宿主工厂返回 null");
		try {
			created.ensureInitialized(screenWidth, screenHeight);
			entry.host = created;
		} catch (RuntimeException exception) {
			try {
				created.release();
			} catch (RuntimeException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}

			throw exception;
		}
	}

	private void resetTemporaryState() {
		for (var entry : entries.values()) {
			entry.temporarilyHidden = false;
		}
	}

	private void releaseAll() {
		RuntimeException failure = null;
		for (var entry : entries.values()) {
			try {
				entry.clear();
			} catch (RuntimeException exception) {
				if (failure == null) {
					failure = exception;
				} else {
					failure.addSuppressed(exception);
				}
			}
		}

		if (failure != null) {
			Lobecorp.LOGGER.warn("Failed to clean up some HUD layers", failure);
		}
	}

	private static final class Entry {
		private final BooleanSupplier visible;
		private final Supplier<? extends IHudHost> factory;
		private final Runnable clearAction;
		private @Nullable IHudHost host;
		private boolean temporarilyHidden;

		private Entry(BooleanSupplier visible, Supplier<? extends IHudHost> factory, Runnable clearAction) {
			this.visible = visible;
			this.factory = factory;
			this.clearAction = clearAction;
		}

		private void clear() {
			RuntimeException failure = null;
			try {
				try {
					release();
				} catch (RuntimeException exception) {
					failure = exception;
				}
				try {
					clearAction.run();
				} catch (RuntimeException exception) {
					if (failure == null) {
						failure = exception;
					} else {
						failure.addSuppressed(exception);
					}
				}
			} finally {
				temporarilyHidden = false;
			}

			if (failure != null) {
				Lobecorp.LOGGER.warn("HUD host cleanup failed", failure);
			}
		}

		private void release() {
			var oldHost = host;
			host = null;
			if (oldHost != null) {
				oldHost.release();
			}
		}
	}
}
