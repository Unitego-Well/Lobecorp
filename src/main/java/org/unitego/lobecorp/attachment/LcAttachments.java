package org.unitego.lobecorp.attachment;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;

import java.util.*;

/// 同一入口可在服务端或客户端显式绑定；两侧的 Level、写入权和生命周期相互独立。
public class LcAttachments {
	private static final Map<Level, State> LEVELS = new IdentityHashMap<>();

	/// 创建并注册绑定；目标已有空间写入者时返回已释放的绑定。
	public static synchronized LcAttachmentBinding bind(ILcTransformTarget target, ILcAttachmentAnchor anchor) {
		return new LcAttachmentBinding(target, anchor);
	}

	/// 查询指定世界与绑定 ID 的绑定；不存在或已清理时返回 `null`。
	public static synchronized @Nullable LcAttachmentBinding get(Level level, UUID id) {
		var state = LEVELS.get(level);
		return state == null ? null : state.bindings.get(id);
	}

	public static synchronized List<LcAttachmentBinding> bindings(Level level) {
		var state = LEVELS.get(level);
		return state == null ? List.of() : state.bindings.values().stream()
				.filter(binding -> !binding.isReleased()).toList();
	}

	public static synchronized List<LcAttachmentSnapshot> snapshots(Level level) {
		return bindings(level).stream().map(LcAttachmentBinding::snapshot).toList();
	}

	/// 根运动等其他显式驱动共享同一写入权，避免两个系统同时修改同一目标。
	public static synchronized void claim(Level level, Object identity, Object writer) {
		tryClaim(level, identity, writer);
	}

	public static synchronized boolean tryClaim(Level level, Object identity, Object writer) {
		var state = LEVELS.computeIfAbsent(level, _ -> new State());
		var previous = state.writers.putIfAbsent(identity, writer);
		return previous == null || previous == writer;
	}

	public static synchronized void releaseWriter(Level level, Object identity, Object writer) {
		var state = LEVELS.get(level);
		if (state == null) {
			return;
		}

		state.writers.remove(identity, writer);
		discardEmpty(level, state);
	}

	public static synchronized void register(LcAttachmentBinding binding) {
		tryRegister(binding);
	}

	public static synchronized boolean tryRegister(LcAttachmentBinding binding) {
		if (!tryClaim(binding.target().level(), binding.target().identity(), binding)) {
			return false;
		}
		LEVELS.get(binding.target().level()).bindings.put(binding.id(), binding);
		return true;
	}

	public static synchronized void unregister(LcAttachmentBinding binding) {
		var state = LEVELS.get(binding.target().level());
		if (state == null) {
			return;
		}

		state.bindings.remove(binding.id(), binding);
		releaseWriter(binding.target().level(), binding.target().identity(), binding);
	}

	/// 依次更新绑定；运行异常释放当前绑定并记录，其他绑定继续更新。
	public static synchronized void tick(Level level) {
		for (var binding : bindings(level)) {
			try {
				binding.update();
			} catch (RuntimeException exception) {
				binding.release();
				Lobecorp.LOGGER.warn("Spatial attachment update failed; attachment released", exception);
			} catch (Error error) {
				binding.release();
				throw error;
			}
		}
	}

	/// 释放指定世界的全部绑定与写入权；世界对象由游戏持有，不在此关闭。
	public static synchronized void clear(Level level) {
		var state = LEVELS.remove(level);
		if (state == null) {
			return;
		}

		new ArrayList<>(state.bindings.values()).forEach(LcAttachmentBinding::release);
		state.writers.clear();
	}

	public static synchronized void releaseTarget(ILcTransformTarget target) {
		var state = LEVELS.get(target.level());
		if (state != null) {
			for (var binding : new ArrayList<>(state.bindings.values())) {
				if (binding.target().identity() == target.identity()) {
					binding.release();
				}
			}
		}
	}

	/// 清理该服务器已不在 `getAllLevels` 中的世界状态，返回被清理的 Level。
	public static synchronized List<ServerLevel> prune(MinecraftServer server) {
		var active = new ArrayList<ServerLevel>();
		server.getAllLevels().forEach(active::add);
		var unloaded = LEVELS.keySet().stream().filter(level -> level instanceof ServerLevel serverLevel
						&& serverLevel.getServer() == server && !active.contains(serverLevel))
				.map(ServerLevel.class::cast).toList();
		unloaded.forEach(LcAttachments::clear);
		return unloaded;
	}

	/// 清理该服务器当前持有的全部世界状态。
	public static synchronized void clear(MinecraftServer server) {
		LEVELS.keySet().stream().filter(level -> level instanceof ServerLevel serverLevel
				&& serverLevel.getServer() == server).toList().forEach(LcAttachments::clear);
	}

	/// 清理客户端世界状态，不影响服务端分区。
	public static synchronized void clearClientWorlds() {
		LEVELS.keySet().stream().filter(Level::isClientSide).toList().forEach(LcAttachments::clear);
	}

	private static void discardEmpty(Level level, State state) {
		if (state.bindings.isEmpty() && state.writers.isEmpty()) {
			LEVELS.remove(level, state);
		}
	}

	private static class State {
		private final Map<UUID, LcAttachmentBinding> bindings = new LinkedHashMap<>();
		private final Map<Object, Object> writers = new IdentityHashMap<>();
	}
}
