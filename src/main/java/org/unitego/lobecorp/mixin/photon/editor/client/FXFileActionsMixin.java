package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.lowdragmc.lowdraglib2.editor.ui.Editor;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Dialog;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.gui.editor.FXFileActions;
import com.lowdragmc.photon.gui.editor.FXProject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.photon.editor.PhotonEffectEditor;
import org.unitego.lobecorp.registry.translation.PhotonEditorTranslationKeys;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorNotificationUtil;
import org.unitego.lobecorp.util.photon.editor.automation.PhotonEffectFileUtil;

import java.io.File;
import java.io.IOException;

@Mixin(FXFileActions.class)
public abstract class FXFileActionsMixin {
	@Redirect(method = "lambda$showExportFxDialog$0", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/fx/FXHelper;clearCache()I"))
	private static int lobecorp$refreshExport(Editor editor, FXProject project, FX fx, File file,
	                                         @Local(ordinal = 1) File target) {
		try {
			PhotonEffectFileUtil.refreshExportedDefinition(target.toPath());
		} catch (IOException | RuntimeException failure) {
			Lobecorp.LOGGER.warn("Effect file exported, but resource refresh failed: file={}", target, failure);
			Dialog.showNotification("文件已导出，刷新资源失败。" + failure.getMessage(), PhotonEditorNotificationUtil.SUCCESS_DURATION_SECONDS).show(editor);
			return 0;
		}
		if (editor instanceof PhotonEffectEditor && editor.getCurrentProject() == project) {
			Dialog.showNotification(PhotonEditorTranslationKeys.EXPORT_SUCCESS, PhotonEditorNotificationUtil.SUCCESS_DURATION_SECONDS)
					.show(editor);
		}
		return 0;
	}

	@Inject(method = "reportResolution", at = @At("HEAD"))
	private static void lobecorp$notifyPackExport(Editor editor, File packFile, Identifier fxId, Component message, CallbackInfo ci) {
		if (!(editor instanceof PhotonEffectEditor)) {
			return;
		}

		var text = Component.translatable(PhotonEditorTranslationKeys.EXPORT_SUCCESS_DETAIL, message.getString()).getString();
		Dialog.showNotification(text, PhotonEditorNotificationUtil.SUCCESS_DURATION_SECONDS).show(editor);
	}
}
