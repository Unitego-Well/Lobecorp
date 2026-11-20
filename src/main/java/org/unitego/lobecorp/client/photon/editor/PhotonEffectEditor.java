package org.unitego.lobecorp.client.photon.editor;

import com.lowdragmc.lowdraglib2.editor.settings.AppearanceSettings;
import com.lowdragmc.lowdraglib2.editor.settings.EditorSettings;
import com.lowdragmc.lowdraglib2.editor.ui.Editor;
import com.lowdragmc.lowdraglib2.editor.ui.EditorWindow;
import com.lowdragmc.photon.gui.editor.FXEditor;
import com.mojang.logging.annotations.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.PhotonEditorTranslationKeys;

import javax.annotation.ParametersAreNonnullByDefault;

/// 与原生入口使用不同窗口身份，标签和恢复流程始终保留扩展编辑器类型。
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PhotonEffectEditor extends FXEditor {
	public static final String COMMAND_NAME = "photon_editor";
	public static final Identifier WINDOW_ID = Lobecorp.id(COMMAND_NAME);

	private @Nullable PhotonCompositionWorkspace compositionWorkspace;
	private boolean applyingViewScale;
	private @Nullable String curveCreationPreset;

	public PhotonEffectEditor() {
		viewMenu.registerMenuCreator((_, menu) -> menu.leaf(PhotonEditorTranslationKeys.COMPOSITION, this::openComposition));
	}

	private void openComposition() {
		var container = compositionWorkspace == null ? null : compositionWorkspace.getViewContainer();
		if (container == null) {
			container = bottomWindow.getLeftTop();
			compositionWorkspace = new PhotonCompositionWorkspace(this);
			container.addView(compositionWorkspace);
		}
		container.selectView(compositionWorkspace);
	}

	public static boolean open() {
		var minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.level == null) {
			return false;
		}

		var existing = EditorWindow.osWindowOf(WINDOW_ID);
		if (existing != null && existing.isOpen()) {
			return existing.getEditorWindow().dockIntoGameWindow();
		}

		EditorWindow.open(WINDOW_ID, PhotonEffectEditor::new).hostAsScreen();
		return true;
	}

	public void applyViewScale(EditorSettings settings, Runnable apply) {
		boolean previous = applyingViewScale;
		applyingViewScale = true;
		try {
			apply.run();

			var appearance = settings.getSettings(AppearanceSettings.ID).orElse(null);
			if (appearance instanceof AppearanceSettings value) {
				var window = getWindow();
				var detached = window == null ? null : window.getOsWindow();
				int requested = value.getScreenScale();
				if (detached != null && detached.isOpen()) {
					if (detached.getGuiScale() != requested) {
						detached.setGuiScale(requested);
					}
				} else if (requested >= 0 && Minecraft.getInstance().options.guiScale().get() != requested) {
					value.onApply(this);
				}
			}
		} finally {
			applyingViewScale = previous;
		}
	}

	public boolean isApplyingViewScale() {
		return applyingViewScale;
	}

	public void createCurveWithPreset(String preset, Runnable create) {
		var previous = curveCreationPreset;
		curveCreationPreset = preset;
		try {
			create.run();
		} finally {
			curveCreationPreset = previous;
		}
	}

	public @Nullable String curveCreationPreset() {
		return curveCreationPreset;
	}

	@Override
	protected void closeCurrentProject() {
		if (compositionWorkspace != null) {
			compositionWorkspace.projectClosed();
		}
		super.closeCurrentProject();
	}

	@Override
	protected Editor createNewEditorInstance() {
		return new PhotonEffectEditor();
	}
}
