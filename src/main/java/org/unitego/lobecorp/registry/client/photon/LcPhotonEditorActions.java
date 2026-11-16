package org.unitego.lobecorp.registry.client.photon;

import com.lowdragmc.lowdraglib2.editor.keymap.EditorAction;
import com.lowdragmc.lowdraglib2.editor.keymap.KeyChord;
import com.lowdragmc.lowdraglib2.editor.keymap.KeyContext;
import com.lowdragmc.lowdraglib2.editor.keymap.KeymapContext;
import com.lowdragmc.lowdraglib2.editor.ui.Editor;
import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.config.photon.PhotonEditorShortcut;
import org.unitego.lobecorp.registry.translation.PhotonEditorTranslationKeys;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorShortcutUtil;

import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.Arrays;
import java.util.Comparator;

public interface LcPhotonEditorActions {
	static void register(Editor editor, BiPredicate<PhotonEditorShortcut, KeymapContext> available, Consumer<PhotonEditorShortcut> handler) {
		for (var action : Arrays.stream(PhotonEditorShortcut.values()).sorted(Comparator.comparing(PhotonEditorShortcut::id)).toList()) {
			int specificity = action.scope() == PhotonEditorShortcut.Scope.STATE
					? KeyContext.SPECIFICITY_STATE : KeyContext.SPECIFICITY_FOCUS;
			var context = KeyContext.notTyping().and(KeyContext.of(value -> available.test(action, value), specificity));
			editor.getKeymap().register(EditorAction.builder(PhotonEditorShortcutUtil.actionId(action.id()))
					.category(PhotonEditorTranslationKeys.SHORTCUTS)
					.displayName(Component.translatable(PhotonEditorTranslationKeys.key("action." + action.id())))
					.defaultChord(KeyChord.parse(action.chord()).orElse(KeyChord.UNBOUND))
					.when(context).onAction(_ -> {
						handler.accept(action);
						return true;
					}).build());
		}
	}
}
