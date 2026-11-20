package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.photon.client.fx.FXData;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FXData.class)
public abstract class PhotonFXDataGuardMixin {
	/// 制作时可先建段后加轨道，原生 FXData 写盘只按轨道判断空时间轴。
	@WrapOperation(method = "serializeNBT", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/fx/timeline/Timeline;isEmpty()Z"))
	private boolean lobecorp$emptyForSave(Timeline timeline, Operation<Boolean> original) {
		return original.call(timeline) && timeline.sections().isEmpty() && timeline.releaseSection() == null;
	}
}
