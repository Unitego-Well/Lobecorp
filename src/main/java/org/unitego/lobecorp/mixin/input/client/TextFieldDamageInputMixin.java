package org.unitego.lobecorp.mixin.input.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.font.TextFieldHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;

import java.util.function.Supplier;

@Mixin(TextFieldHelper.class)
public class TextFieldDamageInputMixin {
	@Shadow
	@Final
	private Supplier<String> getMessageFn;
	@Shadow
	private int cursorPos;
	@Shadow
	private int selectionPos;

	@WrapMethod(method = "insertText(Ljava/lang/String;Ljava/lang/String;)V")
	private void lobecorp$reportInput(String message, String text, Operation<Void> original) {
		String before = getMessageFn.get();
		int start = Math.clamp(Math.min(cursorPos, selectionPos), 0, before.length());
		int end = Math.clamp(Math.max(cursorPos, selectionPos), 0, before.length());
		int removed = before.codePointCount(start, end);
		original.call(message, text);
		String after = getMessageFn.get();
		if (!text.isEmpty() && !before.equals(after)) {
			DamageActionReports.textInput(Math.max(0, after.codePointCount(0, after.length())
					- before.codePointCount(0, before.length()) + removed));
		}
	}
}
