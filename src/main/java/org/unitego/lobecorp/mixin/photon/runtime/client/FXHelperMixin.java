package org.unitego.lobecorp.mixin.photon.runtime.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.lowdragmc.photon.client.fx.FXHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.client.photon.runtime.PhotonOwnedEffectResources;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorProjectGuardUtil;

import java.util.Collection;


/// 原生特效缓存失效时刷新本模组持有的设备准备状态。
@Mixin(FXHelper.class)
public abstract class FXHelperMixin {
	/// 在原生解码丢弃未知对象前检查整份文件，运行态复制复用已读定义。
	@ModifyExpressionValue(method = "readTag(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/nbt/CompoundTag;", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/fx/FXHelper;applyVersionFixes(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"))
	private static CompoundTag lobecorp$checkResource(CompoundTag tag) {
		PhotonEditorProjectGuardUtil.requireSupported(tag);
		return tag;
	}

	@Inject(method = "invalidate", at = @At("RETURN"))
	private static void lobecorp$markOwnedEffectsDirty(Collection<Identifier> locations, CallbackInfo ci) {
		PhotonOwnedEffectResources.resourcesChanged(locations);
	}

	@Inject(method = "clearCache", at = @At("RETURN"))
	private static void lobecorp$markAllEffectsDirty(CallbackInfoReturnable<Integer> ci) {
		PhotonOwnedEffectResources.cacheCleared();
	}
}
