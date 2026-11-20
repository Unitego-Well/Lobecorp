package org.unitego.lobecorp.registry.client.particle;

import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.unitego.lobecorp.client.particle.*;
import org.unitego.lobecorp.client.particle.equipment.ButterflyParticle;
import org.unitego.lobecorp.registry.particle.EgoEquipmentParticleTypes;
import org.unitego.lobecorp.registry.particle.LcParticleTypes;
import org.unitego.lobecorp.registry.particle.VortexParticleTypes;

public interface RegisterParticleProviders {
	public static void registry(RegisterParticleProvidersEvent event) {
		// 保留旧粒子 ID，兼容已有命令和资源引用。
		event.registerSpecial(LcParticleTypes.HORDE_CLEANUP.get(), (_, _, _, _, _, _, _, _, _) -> null);
		event.registerSpriteSet(LcParticleTypes.SIMPLE_DOUBLE_SLASH.get(), SweeperStrikeParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.SIMPLE_LONG_SLASH.get(), SweeperStrikeParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.SIMPLE_SHORT_SLASH.get(), SweeperStrikeParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.BLOOD.get(), BloodParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.SHORT_SMOKE.get(), ShortSmokeParticle.Provider::new);
		event.registerSpriteSet(VortexParticleTypes.PURPLE_VORTEX.get(), PurpleVortexParticle.Provider::new);
		event.registerSpriteSet(EgoEquipmentParticleTypes.SOLEMN_LAMENT_BUTTERFLY_BLACK.get(), ButterflyParticle.Provider::new);
		event.registerSpriteSet(EgoEquipmentParticleTypes.SOLEMN_LAMENT_BUTTERFLY_WHITE.get(), ButterflyParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.QUEEN_REPEL_WAVE.get(), QueenRepelWaveParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.QUEEN_LASER.get(), QueenLaserParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.QUEEN_CHANNEL_LASER.get(), QueenChannelLaserParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.QUEEN_MAGIC_CIRCLE.get(), QueenMagicCircleParticle.Provider::new);
		event.registerSpriteSet(LcParticleTypes.QUEEN_CONVERGENT.get(), QueenConvergentParticle.Provider::new);
	}
}
