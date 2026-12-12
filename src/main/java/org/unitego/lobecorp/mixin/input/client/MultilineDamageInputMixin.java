package org.unitego.lobecorp.mixin.input.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.MultilineTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;

@Mixin(MultilineTextField.class)
public class MultilineDamageInputMixin {
	@Shadow
	private int cursor;
	@Shadow
	private int selectCursor;

	@WrapMethod(method = "insertText")
	private void lobecorp$reportInput(String input, Operation<Void> original) {
		var field = (MultilineTextField) (Object) this;
		String before = field.value();
		int start = Math.clamp(Math.min(cursor, selectCursor), 0, before.length());
		int end = Math.clamp(Math.max(cursor, selectCursor), 0, before.length());
		int removed = before.codePointCount(start, end);
		original.call(input);
		String after = field.value();
		if (!input.isEmpty() && !before.equals(after)) {
			DamageActionReports.textInput(Math.max(0, after.codePointCount(0, after.length())
					- before.codePointCount(0, before.length()) + removed));
		}
	}
}
