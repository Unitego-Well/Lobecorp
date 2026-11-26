package org.unitego.lobecorp.util.photon.editor.automation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.fx.FXRuntime;
import com.lowdragmc.photon.client.fx.fxpack.FXPacks;
import com.lowdragmc.photon.gui.editor.FXInstanceEditing;
import com.lowdragmc.photon.gui.editor.FXProject;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.editor.automation.PhotonEffectCommandException;
import org.unitego.lobecorp.client.photon.editor.automation.PhotonEffectCommandException.Code;
import org.unitego.lobecorp.client.photon.editor.automation.PhotonEffectProjectUtil;
import org.unitego.lobecorp.client.photon.model.project.PhotonExportDefinition;
import org.unitego.lobecorp.mixin.photon.editor.client.PhotonEffectEditorAccessor;
import org.unitego.lobecorp.mixin.photon.editor.client.PhotonDirectoryPackAccessor;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceDocument;
import org.unitego.lobecorp.client.photon.resource.PhotonResourceReader;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorProjectGuardUtil;
import org.unitego.lobecorp.util.photon.editor.PhotonFxPackExportUtil;
import org.unitego.lobecorp.client.photon.editor.automation.PhotonEffectProjectUtil.Handle;
import org.unitego.lobecorp.util.resource.DevelopmentResourceUtil;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import javax.annotation.Nullable;

public class PhotonEffectFileUtil {
	public static List<Path> roots() {
		return DevelopmentResourceUtil.workspaceRoots(List.of(LDLib2.getAssetsDir().toPath().toAbsolutePath().normalize(),
				FXPacks.getFxPacksDir().toPath().toAbsolutePath().normalize()));
	}

	/// 耗时编码只写本次临时文件，进入提交阶段后才发布到正式路径。
	public static Job prepareSave(Handle handle, JsonObject request) throws Exception {
		PhotonEffectEditUtil.validate(handle.project());
		var target = destination(request, handle.project().getSuffix());
		var container = PhotonEffectProjectUtil.container(handle.project());
		var revision = PhotonEffectProjectUtil.revision(handle.project());
		var runtime = handle.editor().runtime;
		boolean overwrite = PhotonEffectJsonUtil.bool(request, "overwrite", false);
		boolean includeState = PhotonEffectJsonUtil.bool(request, "includeState", true);
		var suffix = handle.project().getSuffix();
		return new Job(() -> {
			workspacePath(target.toString());
			Files.createDirectories(target.getParent());
			var temporary = temporary(target, suffix);
			try {
				NbtIo.write(container, temporary);
				return new Prepared(handle, revision, runtime, target, temporary, overwrite, includeState, new JsonObject(), container, null);
			} catch (Exception | Error failure) {
				cleanupTemporary(temporary, failure);
				throw failure;
			}
		});
	}

	public static Job prepareExport(Handle handle, JsonObject request) throws Exception {
		PhotonEffectEditUtil.validate(handle.project());
		var kind = PhotonEffectJsonUtil.string(request, "kind");
		boolean pack = switch (kind) {
			case "definition" -> false;
			case "pack" -> true;
			default -> throw new PhotonEffectCommandException(Code.INVALID_ARGUMENT, kind);
		};
		var suffix = pack ? FXPacks.SUFFIX : FX.SUFFIX;
		var target = destination(request, suffix);
		var exportCopy = PhotonEffectProjectUtil.copy(handle.project());
		var rawFx = PhotonEffectProjectUtil.snapshot(exportCopy).getCompoundOrEmpty("fx");
		var fx = new PhotonExportDefinition(rawFx, Platform.getFrozenRegistry());
		var name = target.getFileName().toString();
		var archive = pack ? PhotonFxPackExportUtil.capture(Lobecorp.NAMESPACE,
				name.substring(0, name.length() - suffix.length()), fx, Platform.getFrozenRegistry()) : null;
		var definition = fx.serializeNBT(Platform.getFrozenRegistry());
		definition.putInt("version", FXProject.VERSION);
		var revision = PhotonEffectProjectUtil.revision(handle.project());
		var runtime = handle.editor().runtime;
		boolean overwrite = PhotonEffectJsonUtil.bool(request, "overwrite", false);
		return new Job(() -> {
			workspacePath(target.toString());
			Files.createDirectories(target.getParent());
			var temporary = temporary(target, suffix);
			try {
				var result = new JsonObject();
				PackExport packExport = null;
				if (archive != null) {
					PhotonResourceDocument originalPack = null;
					if (Files.exists(target)) {
						Files.copy(target, temporary);
						originalPack = PhotonResourceReader.read(temporary);
						PhotonEditorProjectGuardUtil.requireSupported(originalPack);
					}
					archive.write(temporary);
					var document = PhotonResourceReader.read(temporary);
					archive.verify(document, originalPack);
					var effects = FXPacks.listFx(temporary.toFile()).stream().filter(id -> {
						var location = FXHelper.fileLocation(id);
						return archive.definitions().containsKey("assets/" + location.getNamespace() + "/" + location.getPath());
					}).toList();
					packExport = new PackExport(effects, originalPack == null ? null : originalPack.sha256());
					result.addProperty("fileCount", document.entries().size());
					result.addProperty("fxId", archive.fxId().toString());
				} else {
					NbtIo.writeCompressed(definition, temporary);
				}
				result.addProperty("projectId", handle.id());
				result.addProperty("path", target.toString());
				result.addProperty("kind", kind);
				result.add("warnings", new JsonArray());
				return new Prepared(handle, revision, runtime, target, temporary, overwrite, false, result, null, packExport);
			} catch (Exception | Error failure) {
				cleanupTemporary(temporary, failure);
				throw failure;
			}
		});
	}

	public static Path workspacePath(String value) throws IOException {
		var path = Path.of(value);
		var root = roots().getFirst();
		var target = (path.isAbsolute() ? path : root.resolve(path)).toAbsolutePath().normalize();

		var allowed = roots().stream().filter(target::startsWith).findFirst()
				.orElseThrow(() -> new PhotonEffectCommandException(Code.PATH_FORBIDDEN));

		for (var parent = target; parent != null && parent.startsWith(allowed); parent = parent.getParent()) {
			if (Files.isSymbolicLink(parent)) {
				throw new PhotonEffectCommandException(Code.PATH_FORBIDDEN);
			}

			if (Files.exists(parent) && Files.exists(allowed) && !parent.toRealPath().startsWith(allowed.toRealPath())) {
				throw new PhotonEffectCommandException(Code.PATH_FORBIDDEN);
			}
		}

		return target;
	}


	public static Path source(JsonObject request, String suffix) throws IOException {
		var target = workspacePath(PhotonEffectJsonUtil.string(request, "path"));

		if (!target.getFileName().toString().endsWith(suffix)) {
			throw new PhotonEffectCommandException(Code.INVALID_ARGUMENT, suffix);
		}

		if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
			throw new PhotonEffectCommandException(Code.FILE_NOT_FOUND, target.toString());
		}

		return target;
	}

	public static Path destination(JsonObject request, String suffix) throws Exception {
		var target = workspacePath(PhotonEffectJsonUtil.string(request, "path"));

		if (!target.getFileName().toString().endsWith(suffix)) {
			throw new PhotonEffectCommandException(Code.INVALID_ARGUMENT, suffix);
		}

		if (Files.exists(target) && (!PhotonEffectJsonUtil.bool(request, "overwrite", false) || Files.isDirectory(target))) {
			throw new PhotonEffectCommandException(Code.FILE_EXISTS, target.toString());
		}

		PhotonEditorProjectGuardUtil.requireSupportedFile(target.toFile());
		return target;
	}

	/// 资源字节先写临时文件；提交阶段重新校验目标并发布，准备失败清理临时文件。
	public static ResourcePrepared prepareResource(Path target, byte[] bytes, boolean overwrite) throws IOException {
		var destination = workspacePath(target.toString());
		checkResourceTarget(destination, overwrite);
		Files.createDirectories(destination.getParent());
		var temporary = temporary(destination, ".tmp");

		try {
			Files.write(temporary, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
			return new ResourcePrepared(destination, temporary, overwrite);
		} catch (IOException | RuntimeException | Error failure) {
			cleanupTemporary(temporary, failure);
			throw failure;
		}
	}

	private static void checkResourceTarget(Path target, boolean overwrite) {
		PhotonEditorProjectGuardUtil.requireSupportedFile(target.toFile());
		if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)
				&& (!overwrite || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS))) {
			throw new PhotonEffectCommandException(Code.FILE_EXISTS, target.toString());
		}
	}

	/// 清理准备失败留下的临时文件。
	/// 删除失败时附加到首个失败上，保持调用方看到原始异常；发布、覆盖和重读逻辑不在此处理。
	private static void cleanupTemporary(Path temporary, Throwable failure) {
		try {
			Files.deleteIfExists(temporary);
		} catch (IOException | RuntimeException cleanupFailure) {
			failure.addSuppressed(cleanupFailure);
		}
	}

	private static Path temporary(Path target, String suffix) {
		return target.resolveSibling(".mcp-" + UUID.randomUUID() + suffix);
	}

	public static void publishNew(Path prepared, Path target) throws IOException {
		if (target.getFileSystem().getSeparator().equals("\\")) {
			Files.move(prepared, target);
			return;
		}

		try {
			Files.createLink(target, prepared);
		} catch (UnsupportedOperationException unsupported) {
			throw new IOException("目标文件系统不支持无覆盖发布：" + target, unsupported);
		}
	}

	private static void publish(Path source, Path target, boolean overwrite, @Nullable PackExport pack) throws IOException {
		workspacePath(target.toString());
		if (!overwrite || pack != null && pack.baseDigest() == null) {
			try {
				publishNew(source, target);
			} catch (FileAlreadyExistsException exists) {
				throw new PhotonEffectCommandException(Code.FILE_EXISTS, target.toString());
			}
		} else if (pack != null) {
			if (!Files.isRegularFile(target) || !PhotonResourceReader.read(target).sha256().equals(pack.baseDigest())) {
				throw new PhotonEffectCommandException(Code.FILE_CHANGED, target.toString());
			}

			try {
				PhotonFxPackExportUtil.replacePack(source, target);
			} catch (FXPacks.PackInUseException locked) {
				throw new PhotonEffectCommandException(Code.FILE_LOCKED, locked.getMessage());
			}
		} else {
			PhotonEditorProjectGuardUtil.requireSupportedFile(target.toFile());
			Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
	}

	public static void refreshExportedDefinition(Path target) throws IOException {
		var id = FXInstanceEditing.idOf(target.toFile());
		if (id == null) {
			return;
		}

		var location = FXHelper.fileLocation(id);
		var resource = Minecraft.getInstance().getResourceManager().getResource(location);
		if (resource.isPresent() && resource.get().source() instanceof PhotonDirectoryPackAccessor pack) {
			var effective = pack.lobecorp$root().resolve("assets").resolve(location.getNamespace()).resolve(location.getPath());
			if (Files.isRegularFile(effective) && Files.isSameFile(target, effective)) {
				FXHelper.invalidate(List.of(id));
			}
		}
	}

	public static JsonObject savedReceipt(String projectId, String revision, Path target, Runnable updateEditor,
	                                      @Nullable Supplier<JsonObject> fullState) {
		var warnings = new JsonArray();
		try {
			updateEditor.run();
		} catch (RuntimeException failure) {
			warnings.add("文件已保存，更新编辑器文件记录失败。" + failure.getMessage());
		}

		var result = new JsonObject();
		result.addProperty("projectId", projectId);
		result.addProperty("revision", revision);
		result.addProperty("snapshotIncluded", false);
		if (fullState != null) {
			try {
				result = fullState.get();
			} catch (RuntimeException failure) {
				warnings.add("文件已保存，读取编辑器状态失败。" + failure.getMessage());
			}
		}
		result.addProperty("savedPath", target.toString());
		result.add("warnings", warnings);
		return result;
	}

	public record Job(Callable<Prepared> work) {
		public Prepared prepare() throws Exception {
			return work.call();
		}
	}

	public record PackExport(List<Identifier> effects, @Nullable String baseDigest) {
	}

	public record Prepared(Handle handle, String revision, FXRuntime runtime, Path target, Path temporary,
	                       boolean overwrite,
	                       boolean includeState, JsonObject exported,
	                       CompoundTag expectedContainer, @Nullable PackExport pack) implements AutoCloseable {
		public boolean projectSave() {
			return expectedContainer != null;
		}

		public JsonObject commit() throws Exception {
			var current = PhotonEffectProjectUtil.require(handle.id());
			if (current.project() != handle.project() || current.editor() != handle.editor()) {
				throw new PhotonEffectCommandException(Code.PROJECT_CLOSED);
			}
			if (!revision.equals(PhotonEffectProjectUtil.revision(current.project())) || current.editor().runtime != runtime) {
				throw new PhotonEffectCommandException(Code.REVISION_CONFLICT);
			}
			workspacePath(target.toString());
			if (pack == null && FXPacks.isFileLocked(target.toFile())) {
				throw new PhotonEffectCommandException(Code.FILE_LOCKED);
			}
			if (projectSave()) {
				if (!expectedContainer.equals(PhotonEffectProjectUtil.container(current.project()))) {
					throw new PhotonEffectCommandException(Code.REVISION_CONFLICT, "工程容器或元数据已发生变化。");
				}
			}
			publish(temporary, target, overwrite, pack);

			if (!projectSave()) {
				try {
					if (pack == null) {
						refreshExportedDefinition(target);
					} else {
						var changed = PhotonFxPackExportUtil.effectivePackIds(target.toFile(), pack.effects());
						if (!changed.isEmpty()) {
							FXHelper.invalidate(changed);
						}
					}
				} catch (IOException | RuntimeException failure) {
					exported.getAsJsonArray("warnings").add("文件已导出，刷新资源失败。" + failure.getMessage());
				}
				return exported;
			}

			return savedReceipt(handle.id(), revision, target, () -> {
				var accessor = (PhotonEffectEditorAccessor) handle.editor();
				accessor.lobecorp$setProjectFile(target.toFile());
				accessor.lobecorp$recordRecentProject();
			}, includeState ? () -> PhotonEffectProjectUtil.describe(handle) : null);
		}

		@Override
		public void close() throws IOException {
			Files.deleteIfExists(temporary);
		}
	}

	/// 资源写入沿用工程的准备／提交边界，不属于 FX 撤销历史。
	public record ResourcePrepared(Path target, Path temporary, boolean overwrite) implements AutoCloseable {
		public void commit() throws Exception {
			workspacePath(target.toString());
			checkResourceTarget(target, overwrite);
			publish(temporary, target, overwrite, null);
		}

		@Override
		public void close() throws IOException {
			Files.deleteIfExists(temporary);
		}
	}
}
