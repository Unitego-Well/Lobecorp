package org.unitego.lobecorp;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.unitego.abnormalities.QueenSprite;
import org.unitego.lobecorp.client.particle.QueenChannelLaserParticle;
import org.unitego.lobecorp.client.particle.QueenConvergentParticle;
import org.unitego.lobecorp.client.particle.QueenLaserParticle;
import org.unitego.lobecorp.client.particle.QueenMagicCircleParticle;

@Mod(value = Lobecorp.NAMESPACE, dist = Dist.CLIENT)
public class LobecorpClient {
	public LobecorpClient(IEventBus iEventBus, ModContainer modContainer) {
		QueenSprite.bind(new QueenSprite.Renderers(QueenLaserParticle.Provider::new, QueenChannelLaserParticle.Provider::new,
				QueenMagicCircleParticle.Provider::new, QueenConvergentParticle.Provider::new));
	}
}
