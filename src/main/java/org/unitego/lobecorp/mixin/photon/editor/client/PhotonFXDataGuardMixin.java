package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.photon.client.fx.FXData;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.unitego.lobecorp.client.photon.runtime.creation.IPhotonRuntimeCreationAccess.LayoutInput;

import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

@Mixin(FXData.class)
public abstract class PhotonFXDataGuardMixin implements LayoutInput {
	@Unique
	private @Nullable UnaryOperator<Map<UUID, IFXObject>> lobecorp$layout;

	@Override
	public void lobecorp$setLayout(@Nullable UnaryOperator<Map<UUID, IFXObject>> layout) {
		lobecorp$layout = layout;
	}

	@Override
	public @Nullable UnaryOperator<Map<UUID, IFXObject>> lobecorp$takeLayout() {
		var layout = lobecorp$layout;
		lobecorp$layout = null;
		return layout;
	}

	/// 制作时可先建段后加轨道，原生 FXData 写盘只按轨道判断空时间轴。
	@WrapOperation(method = "serializeNBT", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/fx/timeline/Timeline;isEmpty()Z"))
	private boolean lobecorp$emptyForSave(Timeline timeline, Operation<Boolean> original) {
		return original.call(timeline) && timeline.sections().isEmpty() && timeline.releaseSection() == null;
	}
}
