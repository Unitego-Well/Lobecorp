package org.unitego.lobecorp.mixin.photon.editor.client;

import com.lowdragmc.photon.client.fx.fxpack.FXPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@Mixin(FXPacks.class)
public interface PhotonPackFileAccessor {
	@Invoker("release")
	static void lobecorp$release(File pack) {
		throw new UnsupportedOperationException();
	}

	@Invoker("replace")
	static void lobecorp$replace(Path prepared, Path target, Runnable release) throws IOException {
		throw new UnsupportedOperationException();
	}
}
