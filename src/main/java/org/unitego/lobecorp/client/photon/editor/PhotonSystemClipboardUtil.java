package org.unitego.lobecorp.client.photon.editor;

import com.lowdragmc.photon.client.gameobject.emitter.data.fixer.LegacyCurves;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Dynamic;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import org.unitego.lobecorp.util.photon.clipboard.PhotonObjectClipboardUtil;
import org.unitego.lobecorp.util.photon.clipboard.PhotonSubClipboardUtil;

public class PhotonSystemClipboardUtil {
	/// 一次操作允许的最大条目数。
	public static final int MAX_ITEMS = 4096;
	/// 格式内的内容类型；与普通文本剪贴板互不混用。
	public static final String KEYS = "keys", TRACKS = "tracks", CLIPS = "clips", RESOURCE = "resource", MODULE = "module";
	/// 系统剪贴板文本的类型标识及版本，避免把普通文本解释为编辑器数据。
	private static final String PREFIX = "LOBECORP_PHOTON:1\n";
	/// 单次剪贴板文本上限，单位字符，避免误粘贴过大的外部内容。
	private static final int MAX_TEXT_LENGTH = 4 * 1024 * 1024;
	/// 只缓存未变化的协议文本解析结果，不缓存粒子或编辑器对象。
	private static String cachedText = "";
	private static CompoundTag cachedEnvelope;

	public static void write(String kind, CompoundTag data) {
		var envelope = new CompoundTag();
		envelope.putString("kind", kind);
		if (containsNativeCurves(kind)) {
			envelope.putInt(LegacyCurves.FORMAT_KEY, LegacyCurves.FORMAT);
		}
		envelope.put("data", data.copy());
		String text = PREFIX + envelope;

		if (text.length() > MAX_TEXT_LENGTH) {
			throw new IllegalArgumentException();
		}
		Minecraft.getInstance().keyboardHandler.setClipboard(text);
	}

	public static boolean hasContent() {
		return Minecraft.getInstance().keyboardHandler.getClipboard().startsWith(PREFIX);
	}

	public static String kind() {
		var envelope = readEnvelope();
		return envelope == null ? "" : envelope.getStringOr("kind", "");
	}

	public static CompoundTag read(String kind) {
		var envelope = readEnvelope();
		return envelope != null && kind.equals(envelope.getStringOr("kind", ""))
				? envelope.getCompound("data").map(CompoundTag::copy).orElse(null) : null;
	}

	private static CompoundTag readEnvelope() {
		String text = Minecraft.getInstance().keyboardHandler.getClipboard();

		if (!text.startsWith(PREFIX) || text.length() > MAX_TEXT_LENGTH) {
			cachedText = "";
			cachedEnvelope = null;
			return null;
		}

		if (text.equals(cachedText)) {
			return cachedEnvelope;
		}
		cachedText = text;
		cachedEnvelope = null;

		try {
			cachedEnvelope = TagParser.parseCompoundFully(text.substring(PREFIX.length()));
			if (containsNativeCurves(cachedEnvelope.getStringOr("kind", ""))
					&& cachedEnvelope.getIntOr(LegacyCurves.FORMAT_KEY, 0) < LegacyCurves.FORMAT
					&& cachedEnvelope.get("data") instanceof CompoundTag data) {
				var curves = LegacyCurves.normalizeTree(new Dynamic<>(NbtOps.INSTANCE, data));
				cachedEnvelope.put("data", LegacyCurves.stampEnvelope(curves).cast(NbtOps.INSTANCE));
			}
		} catch (CommandSyntaxException | RuntimeException _) {
			cachedEnvelope = null;
		}

		return cachedEnvelope;
	}

	private static boolean containsNativeCurves(String kind) {
		return switch (kind) {
			case TRACKS, CLIPS, PhotonObjectClipboardUtil.OBJECTS, PhotonSubClipboardUtil.KIND -> true;
			default -> false;
		};
	}
}
