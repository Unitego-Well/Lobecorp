package org.unitego.lobecorp.mixin.geckolib.client;

import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.GeckoLibResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GeckoLibResources.class)
public interface GeckoLibResourcesAccessor {
	@Accessor("ANIMATIONS")
	static void lobecorp$animations(BakedAnimationCache animations) {
		throw new UnsupportedOperationException();
	}
}
