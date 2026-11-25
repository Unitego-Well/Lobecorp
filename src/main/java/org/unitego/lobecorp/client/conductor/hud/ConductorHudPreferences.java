package org.unitego.lobecorp.client.conductor.hud;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.registry.translation.ConductorTranslationKeys;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public class ConductorHudPreferences {
	/// 指挥家 HUD 偏好设置的文件名。
	private static final String FILE_NAME = "lobecorp-conductor-hud.properties";
	/// 偏好设置原子保存时临时文件的后缀。
	private static final String TEMP_SUFFIX = ".tmp";
	/// 成员面板折叠偏好的持久化键。
	private static final String ROSTER_KEY = "rosterCollapsed";
	/// 技能面板折叠偏好的持久化键。
	private static final String SKILLS_KEY = "skillsCollapsed";
	/// 减弱动态效果偏好的持久化键。
	private static final String MOTION_KEY = "reduceMotion";
	/// 编队模式偏好的持久化键。
	private static final String FORMATION_KEY = "formationMode";
	/// 读取 HUD 偏好设置失败时的日志文本。
	private static final String READ_FAILURE = "Could not read conductor HUD preferences";
	/// 保存 HUD 偏好设置失败时的日志文本。
	private static final String WRITE_FAILURE = "Could not save conductor HUD preferences";
	private static final SystemToast.SystemToastId SAVE_FAILURE_TOAST = new SystemToast.SystemToastId();

	public boolean rosterCollapsed;
	public boolean skillsCollapsed;
	public boolean reduceMotion;
	public ConductorData.FormationMode formationMode = ConductorData.FormationMode.FORMATION;

	public static ConductorHudPreferences load() {
		var result = new ConductorHudPreferences();
		Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);

		if (!Files.isRegularFile(path)) {
			return result;
		}

		var values = new Properties();

		try (var reader = Files.newBufferedReader(path)) {
			values.load(reader);
			result.rosterCollapsed = Boolean.parseBoolean(values.getProperty(ROSTER_KEY));
			result.skillsCollapsed = Boolean.parseBoolean(values.getProperty(SKILLS_KEY));
			result.reduceMotion = Boolean.parseBoolean(values.getProperty(MOTION_KEY));
			result.formationMode = ConductorData.FormationMode.valueOf(values.getProperty(FORMATION_KEY, result.formationMode.name()));
		} catch (IOException | IllegalArgumentException exception) {
			LogUtils.getLogger().warn(READ_FAILURE, exception);
		}

		return result;
	}

	public void save() {
		Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
		try {
			write(path);
		} catch (IOException exception) {
			LogUtils.getLogger().warn(WRITE_FAILURE, exception);
			SystemToast.addOrUpdate(Minecraft.getInstance().getToastManager(), SAVE_FAILURE_TOAST,
					Component.translatable(ConductorTranslationKeys.HUD_PREFERENCES_SAVE_FAILED), Component.literal(FILE_NAME));
		}
	}

	public void write(Path path) throws IOException {
		var values = new Properties();
		values.setProperty(ROSTER_KEY, Boolean.toString(rosterCollapsed));
		values.setProperty(SKILLS_KEY, Boolean.toString(skillsCollapsed));
		values.setProperty(MOTION_KEY, Boolean.toString(reduceMotion));
		values.setProperty(FORMATION_KEY, formationMode.name());

		Path directory = path.toAbsolutePath().getParent();
		Files.createDirectories(directory);
		Path temporary = Files.createTempFile(directory, FILE_NAME, TEMP_SUFFIX);
		try {
			try (var writer = Files.newBufferedWriter(temporary)) {
				values.store(writer, null);
			}

			try {
				Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException | FileAlreadyExistsException unsupported) {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException exception) {
			try {
				Files.deleteIfExists(temporary);
			} catch (IOException cleanup) {
				exception.addSuppressed(cleanup);
			}

			throw exception;
		}
	}
}
