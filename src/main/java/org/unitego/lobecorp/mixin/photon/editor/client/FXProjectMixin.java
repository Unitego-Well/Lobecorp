package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.photon.client.gameobject.emitter.data.fixer.LegacyCurves;
import com.lowdragmc.photon.client.gameobject.emitter.data.fixer.PhotonFXProjectDataFixer;
import com.lowdragmc.photon.gui.editor.FXProject;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.photon.playback.PhotonProjectPreviewAccess;
import org.unitego.lobecorp.util.photon.playback.PhotonProjectPreviewUtil;

import javax.annotation.Nullable;


@Mixin(FXProject.class)
public abstract class FXProjectMixin implements PhotonProjectPreviewAccess {
	private static final int CURVE_HANDLE_VERSION = 6;
	private static final int CURVE_ENVELOPE_VERSION = 10;

	@Unique
	private @Nullable CompoundTag lobecorp$projectPreview;

	@Override
	public @Nullable CompoundTag lobecorp$projectPreview() {
		return lobecorp$projectPreview == null ? null : lobecorp$projectPreview.copy();
	}

	@Override
	public void lobecorp$projectPreview(@Nullable CompoundTag source) {
		lobecorp$projectPreview = source == null ? null : PhotonProjectPreviewUtil.checkedCopy(source);
	}

	@Inject(method = "serializeProject", at = @At("RETURN"))
	private void lobecorp$storeProjectPreview(ValueOutput output, CallbackInfo ci) {
		if (lobecorp$projectPreview != null) {
			output.store(PhotonProjectPreviewUtil.PROJECT_FIELD, ExtraCodecs.NBT, lobecorp$projectPreview.copy());
		}
	}

	@WrapOperation(method = "deserialize", at = @At(value = "INVOKE",
			target = "Lcom/lowdragmc/photon/client/gameobject/emitter/data/fixer/PhotonFXProjectDataFixer;applyFixes(IILnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"))
	private CompoundTag lobecorp$readProjectExtensions(PhotonFXProjectDataFixer fixer, int from, int to,
	                                                   CompoundTag data, Operation<CompoundTag> original) {
		var fixed = original.call(fixer, from, to, data);
		var saved = fixed.get(PhotonProjectPreviewUtil.PROJECT_FIELD);
		if (saved != null && !(saved instanceof CompoundTag)) {
			throw new IllegalArgumentException("工程测试定义必须为NBT复合标签。");
		}

		var preview = (CompoundTag) saved;
		if (preview != null && preview.get("tracks") instanceof ListTag tracks && from < CURVE_ENVELOPE_VERSION) {
			Dynamic<?> curves = new Dynamic<>(NbtOps.INSTANCE, tracks);
			if (from < CURVE_HANDLE_VERSION) {
				curves = LegacyCurves.normalizeTree(curves);
			}
			preview = preview.copy();
			preview.put("tracks", LegacyCurves.stampEnvelope(curves).cast(NbtOps.INSTANCE));
			fixed = fixed.copy();
			fixed.put(PhotonProjectPreviewUtil.PROJECT_FIELD, preview);
		}

		lobecorp$projectPreview(preview);
		return fixed;
	}

	@Inject(method = "deserializeProject", at = @At("RETURN"))
	private void lobecorp$readProjectPreview(ValueInput input, CallbackInfo ci) {
		var saved = input.read(PhotonProjectPreviewUtil.PROJECT_FIELD, ExtraCodecs.NBT);

		if (saved.isPresent() && !(saved.get() instanceof CompoundTag)) {
			throw new IllegalArgumentException("工程测试定义必须为NBT复合标签。");
		}

		lobecorp$projectPreview(saved.orElse(null) instanceof CompoundTag tag ? tag : null);
	}

}
