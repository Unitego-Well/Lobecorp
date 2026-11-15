package org.unitego.lobecorp.mixin.input.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;

@Mixin(EditBox.class)
public class EditBoxDamageInputMixin {
	@WrapMethod(method = "insertText")
	private void lobecorp$reportInput(String input, Operation<Void> original) {
		var box = (EditBox) (Object) this;
		String before = box.getValue();
		int selected = box.getHighlighted().codePointCount(0, box.getHighlighted().length());
		original.call(input);
		String after = box.getValue();
		if (box.isFocused() && !input.isEmpty() && !before.equals(after)) {
			int count = after.codePointCount(0, after.length()) - before.codePointCount(0, before.length()) + selected;
			DamageActionReports.textInput(Math.max(0, count));
		}
	}
}
