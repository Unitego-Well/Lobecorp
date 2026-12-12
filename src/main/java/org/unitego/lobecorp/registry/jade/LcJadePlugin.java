package org.unitego.lobecorp.registry.jade;

import net.minecraft.world.entity.Entity;
import org.unitego.lobecorp.client.jade.LcEntityComponentProvider;
import org.unitego.lobecorp.jade.LcEntityDataProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class LcJadePlugin implements IWailaPlugin {
	@Override
	public void register(IWailaCommonRegistration registration) {
		registration.registerEntityDataProvider(LcEntityDataProvider.INSTANCE, Entity.class);
	}

	@Override
	public void registerClient(IWailaClientRegistration registration) {
		registration.registerEntityComponent(LcEntityComponentProvider.INSTANCE, Entity.class);
	}
}
