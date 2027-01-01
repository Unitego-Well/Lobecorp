package org.unitego.lobecorp.mixin.photon.performance.client;

import com.lowdragmc.lowdraglib2.utils.PersistedParser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.unitego.lobecorp.util.photon.performance.PhotonFXLoadDiagnosticsUtil;
import org.unitego.lobecorp.util.photon.performance.PhotonFXLoadDiagnosticsUtil.Stage;

import java.util.function.Supplier;

@Mixin(PersistedParser.class)
public abstract class PhotonFactoryDeserializeDiagnosticsMixin {
	// 只包装传入的构造器，计时仍在 decode 调用 get() 时开始，不依赖匿名 Codec 的编译编号。
	@ModifyVariable(method = "createCodec", at = @At("HEAD"), argsOnly = true)
	private static <T> Supplier<T> lobecorp$create(Supplier<T> creator) {
		return () -> {
			if (PhotonFXLoadDiagnosticsUtil.skipDetails()) {
				return creator.get();
			}

			return PhotonFXLoadDiagnosticsUtil.call(
					PhotonFXLoadDiagnosticsUtil.beginDetail(Stage.FACTORY_CREATE, "", ""), _ -> creator.get());
		};
	}
}
