package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.lowdraglib2.editor.ui.Editor;
import com.lowdragmc.lowdraglib2.editor.ui.EditorWindow;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextElement;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.photon.editor.PhotonEditorTools;
import org.unitego.lobecorp.client.photon.editor.PhotonEffectEditor;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorTitleUtil;

@Mixin(EditorWindow.class)
public abstract class EditorWindowMixin {
	@WrapMethod(method = "hostAsScreen")
	private void lobecorp$hostOnClientThread(Operation<Void> original) {
		var client = Minecraft.getInstance();
		if (client == null) {
			return;
		}
		if (!client.isSameThread()) {
			var window = (EditorWindow) (Object) this;
			client.execute(window::hostAsScreen);
			return;
		}
		var window = client.getWindow();
		if (window == null || window.handle() == 0 || client.mouseHandler == null) {
			return;
		}
		if (client.mouseHandler.isMouseGrabbed()) {
			client.mouseHandler.releaseMouse();
		}
		original.call();
	}

	@WrapOperation(method = "/^(createEditorButton|lambda\\$createEditorButton\\$\\d+)$/", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/lowdraglib2/editor/ui/Editor;getTitle()Lnet/minecraft/network/chat/Component;"))
	private static Component lobecorp$compactTitle(Editor editor, Operation<Component> original) {
		return PhotonEditorTitleUtil.title(editor, original.call(editor));
	}

	@WrapMethod(method = "showEditor(Lcom/lowdragmc/lowdraglib2/editor/ui/Editor;)V")
	private void lobecorp$refreshShownControls(Editor editor, Operation<Void> original) {
		var window = (EditorWindow) (Object) this;
		var previous = window.getCurrentEditor();
		original.call(editor);

		if (previous != window.getCurrentEditor()) {
			PhotonEditorTools.refreshControls(window);
		}
	}

	@WrapMethod(method = "removeEditor(Lcom/lowdragmc/lowdraglib2/editor/ui/Editor;)V")
	private void lobecorp$refreshClosedControls(Editor editor, Operation<Void> original) {
		var window = (EditorWindow) (Object) this;
		var previous = window.getCurrentEditor();
		original.call(editor);

		// 非空的新归属已由 showEditor 通知；这里补齐最后一个标签关闭。
		if (previous != null && window.getCurrentEditor() == null) {
			PhotonEditorTools.refreshControls(window);
		}
	}

	@Inject(method = "createEditorButton", at = @At("RETURN"))
	private void lobecorp$pathTooltip(Editor editor, CallbackInfoReturnable<UIElement> ci) {
		if (!(editor instanceof PhotonEffectEditor)) {
			return;
		}

		for (var child : ci.getReturnValue().getChildren()) {
			if (!(child instanceof TextElement)) {
				continue;
			}

			child.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> PhotonEditorTitleUtil.appendPathTooltip(editor, event));
			return;
		}
	}
}
