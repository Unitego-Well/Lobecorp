package org.unitego.lobecorp.client.animation;

import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.network.tc.animation.LcAnimationContentPayload;

import java.nio.charset.StandardCharsets;
import java.util.*;

/// 服务器基础内容仅存在当前连接内，不写资源包或本地磁盘。
public class LcClientAnimationContents {
	private static final Map<String, LcAnimationContent> CONTENT = new HashMap<>();
	private static final Reassembly PENDING = new Reassembly();

	public static @Nullable LcAnimationContent get(String version) {
		return CONTENT.get(version);
	}

	public static void receive(LcAnimationContentPayload payload) {
		if (CONTENT.containsKey(payload.version())) {
			return;
		}

		var bytes = PENDING.receive(payload.version(), payload.index(), payload.count(), payload.bytes());
		if (bytes == null) {
			return;
		}
		PENDING.remove(payload.version());

		try {
			var json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
			var content = LcAnimationContent.of(payload.modelId(), payload.animationId(),
					json.get("model").getAsString(), json.get("animation").getAsString());
			if (!content.version().equals(payload.version())) {
				PENDING.warn(payload.version(), "内容版本校验失败，实际版本为 " + content.version());
				return;
			}
			CONTENT.put(content.version(), content);
			LcClientAnimations.contentReady(content.version());
		} catch (RuntimeException invalid) {
			if (PENDING.warned.add(payload.version())) {
				Lobecorp.LOGGER.warn("忽略无法读取的服务器动画内容：版本={}，模型={}，动画={}",
						payload.version(), payload.modelId(), payload.animationId(), invalid);
			}
		}
	}

	public static void clear() {
		CONTENT.clear();
		PENDING.clear();
	}

	/// 只接管调用方独占的分块；完整之前不分配拼接缓冲区。
	protected static class Reassembly {
		private final Map<String, PendingAssembly> pending = new HashMap<>();
		private final Set<String> warned = new HashSet<>();

		protected byte @Nullable [] receive(String version, int index, int count, byte[] bytes) {
			if (count <= 0 || index < 0 || index >= count) {
				pending.remove(version);
				warn(version, "分块索引或数量无效：index=" + index + "，count=" + count);
				return null;
			}

			var assembly = pending.computeIfAbsent(version, _ -> new PendingAssembly(count));
			if (assembly.count != count) {
				pending.remove(version);
				warn(version, "分块数量不一致：expected=" + assembly.count + "，actual=" + count);
				return null;
			}

			if (assembly.totalBytes - (assembly.chunks.containsKey(index) ? assembly.chunks.get(index).length : 0)
					+ bytes.length > Integer.MAX_VALUE) {
				pending.remove(version);
				warn(version, "内容总长度超出可拼接范围");
				return null;
			}

			return assembly.receive(index, bytes);
		}

		private void warn(String version, String reason) {
			if (warned.add(version)) {
				Lobecorp.LOGGER.warn("已丢弃异常服务器动画内容：版本={}，原因={}", version, reason);
			}
		}

		protected void remove(String version) {
			pending.remove(version);
		}

		protected void clear() {
			pending.clear();
			warned.clear();
		}
	}

	private static class PendingAssembly {
		private final Map<Integer, byte[]> chunks = new HashMap<>();
		private final int count;
		private long totalBytes;

		private PendingAssembly(int count) {
			this.count = count;
		}

		private byte @Nullable [] receive(int index, byte[] bytes) {
			var previous = chunks.get(index);
			long nextSize = totalBytes - (previous == null ? 0 : previous.length) + bytes.length;
			if (nextSize > Integer.MAX_VALUE) {
				chunks.clear();
				totalBytes = 0;
				return null;
			}
			int nextBytes = (int) nextSize;
			chunks.put(index, bytes);
			totalBytes = nextBytes;
			if (chunks.size() != count) {
				return null;
			}

			var result = new byte[Math.toIntExact(totalBytes)];
			int offset = 0;
			for (int slot = 0; slot < count; slot++) {
				var chunk = Objects.requireNonNull(chunks.get(slot));
				System.arraycopy(chunk, 0, result, offset, chunk.length);
				offset += chunk.length;
			}

			return result;
		}
	}
}
