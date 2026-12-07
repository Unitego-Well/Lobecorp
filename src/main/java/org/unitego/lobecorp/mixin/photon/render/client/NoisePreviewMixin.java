package org.unitego.lobecorp.mixin.photon.render.client;

import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import com.lowdragmc.photon.client.gameobject.emitter.data.NoiseSetting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.photon.render.PhotonNoisePreviewState;

@Mixin(NoiseSetting.NoisePreview.class)
public abstract class NoisePreviewMixin {
	@Shadow
	private int cachedCols;
	@Shadow
	private int cachedRows;
	@Shadow
	private float[] cachedValues;

	@Inject(method = "drawInternal", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lcom/lowdragmc/photon/client/gameobject/emitter/data/NoiseSetting$NoisePreview;ensureCache(IILcom/lowdragmc/photon/client/gameobject/emitter/data/NoiseSetting$Quality;)V"), cancellable = true)
	private void lobecorp$batchPreview(GUIContext graphics, float x, float y, float width, float height, CallbackInfo ci) {
		ci.cancel();
		if (!Float.isFinite(width) || !Float.isFinite(height)) {
			return;
		}

		var colors = new int[cachedCols * cachedRows];
		for (int column = 0; column < cachedCols; column++) {
			for (int row = 0; row < cachedRows; row++) {
				int gray = Math.clamp((int) (cachedValues[column * cachedRows + row] * 255), 0, 255);
				colors[row * cachedCols + column] = 0xff000000 | gray << 16 | gray << 8 | gray;
			}
		}
		graphics.addGuiElement(new PhotonNoisePreviewState(graphics.pose.copyPose(), x, y,
				width / cachedCols, height / cachedRows, cachedCols, cachedRows, colors,
				graphics.elementColor, graphics.peekScissor()));
	}
}
