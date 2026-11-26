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
	/// 亮色主题偏好的持久化键。
	private static final String LIGHT_THEME_KEY = "lightTheme";
	/// 技能面板钉住偏好的持久化键。
	private static final String SKILLS_PINNED_KEY = "skillsPinned";
	/// 技能面板横向位置偏好的持久化键。
	private static final String SKILL_PANEL_X_KEY = "skillPanelX";
	/// 技能面板纵向位置偏好的持久化键。
	private static final String SKILL_PANEL_Y_KEY = "skillPanelY";
	/// 技能面板宽度偏好的持久化键。
	private static final String SKILL_PANEL_W_KEY = "skillPanelWidth";
	/// 技能面板高度偏好的持久化键。
	private static final String SKILL_PANEL_H_KEY = "skillPanelHeight";
	/// 花名册面板横向位置偏好的持久化键。
	private static final String ROSTER_PANEL_X_KEY = "rosterPanelX";
	/// 花名册面板纵向位置偏好的持久化键。
	private static final String ROSTER_PANEL_Y_KEY = "rosterPanelY";
	/// 花名册面板宽度偏好的持久化键。
	private static final String ROSTER_PANEL_W_KEY = "rosterPanelWidth";
	/// 花名册面板高度偏好的持久化键。
	private static final String ROSTER_PANEL_H_KEY = "rosterPanelHeight";
	/// 读取 HUD 偏好设置失败时的日志文本。
	private static final String READ_FAILURE = "Could not read conductor HUD preferences";
	/// 保存 HUD 偏好设置失败时的日志文本。
	private static final String WRITE_FAILURE = "Could not save conductor HUD preferences";
	private static final SystemToast.SystemToastId SAVE_FAILURE_TOAST = new SystemToast.SystemToastId();

	public boolean rosterCollapsed = true;
	public boolean skillsCollapsed = true;
	public boolean reduceMotion;
	public boolean lightTheme;
	public boolean skillsPinned;
	public int skillPanelX = -1;
	public int skillPanelY = -1;
	public int skillPanelWidth = -1;
	public int skillPanelHeight = -1;
	public int rosterPanelX = -1;
	public int rosterPanelY = -1;
	public int rosterPanelWidth = -1;
	public int rosterPanelHeight = -1;
	public ConductorData.FormationMode formationMode = ConductorData.FormationMode.FORMATION;

	private static int parseInt(Properties values, String key, int fallback) {
		String raw = values.getProperty(key);

		if (raw == null || raw.isBlank()) {
			return fallback;
		}

		try {
			return Integer.parseInt(raw.trim());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	public static ConductorHudPreferences load() {
		var result = new ConductorHudPreferences();
		Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);

		if (!Files.isRegularFile(path)) {
			return result;
		}

		var values = new Properties();

		try (var reader = Files.newBufferedReader(path)) {
			values.load(reader);
			result.rosterCollapsed = Boolean.parseBoolean(values.getProperty(ROSTER_KEY, Boolean.toString(result.rosterCollapsed)));
			result.skillsCollapsed = Boolean.parseBoolean(values.getProperty(SKILLS_KEY, Boolean.toString(result.skillsCollapsed)));
			result.reduceMotion = Boolean.parseBoolean(values.getProperty(MOTION_KEY));
			result.lightTheme = Boolean.parseBoolean(values.getProperty(LIGHT_THEME_KEY));
			result.skillsPinned = Boolean.parseBoolean(values.getProperty(SKILLS_PINNED_KEY));
			result.skillPanelX = parseInt(values, SKILL_PANEL_X_KEY, -1);
			result.skillPanelY = parseInt(values, SKILL_PANEL_Y_KEY, -1);
			result.skillPanelWidth = parseInt(values, SKILL_PANEL_W_KEY, -1);
			result.skillPanelHeight = parseInt(values, SKILL_PANEL_H_KEY, -1);
			result.rosterPanelX = parseInt(values, ROSTER_PANEL_X_KEY, -1);
			result.rosterPanelY = parseInt(values, ROSTER_PANEL_Y_KEY, -1);
			result.rosterPanelWidth = parseInt(values, ROSTER_PANEL_W_KEY, -1);
			result.rosterPanelHeight = parseInt(values, ROSTER_PANEL_H_KEY, -1);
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
		values.setProperty(LIGHT_THEME_KEY, Boolean.toString(lightTheme));
		values.setProperty(SKILLS_PINNED_KEY, Boolean.toString(skillsPinned));
		values.setProperty(SKILL_PANEL_X_KEY, Integer.toString(skillPanelX));
		values.setProperty(SKILL_PANEL_Y_KEY, Integer.toString(skillPanelY));
		values.setProperty(SKILL_PANEL_W_KEY, Integer.toString(skillPanelWidth));
		values.setProperty(SKILL_PANEL_H_KEY, Integer.toString(skillPanelHeight));
		values.setProperty(ROSTER_PANEL_X_KEY, Integer.toString(rosterPanelX));
		values.setProperty(ROSTER_PANEL_Y_KEY, Integer.toString(rosterPanelY));
		values.setProperty(ROSTER_PANEL_W_KEY, Integer.toString(rosterPanelWidth));
		values.setProperty(ROSTER_PANEL_H_KEY, Integer.toString(rosterPanelHeight));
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
