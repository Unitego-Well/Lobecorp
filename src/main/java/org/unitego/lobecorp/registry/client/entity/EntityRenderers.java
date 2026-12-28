package org.unitego.lobecorp.registry.client.entity;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.client.entity.abnormalitie.StandInAbnormalityRenderer;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.geckolib.renderer.GeoEntityRenderer;
import org.unitego.lobecorp.client.entity.model.EntityGeoModel;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.renderer.TheQueenOfHatredRenderer;
import org.unitego.lobecorp.client.entity.projectile.renderer.MagicStarRenderer;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;

public interface EntityRenderers {
	public static void onRegister(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get(), StandInAbnormalityRenderer::new);
		for (var holder : AbnormalitieEntityTypes.CATALOG_STAND_INS.values()) {
			event.registerEntityRenderer(holder.get(), StandInAbnormalityRenderer::new);
		}
		event.registerEntityRenderer(AbnormalitieEntityTypes.TRAINING_RABBITS.get(),
				context -> new GeoEntityRenderer<>(context, new EntityGeoModel<>(Identifier.parse("ego_abnormalities:entity/training_rabbits"))));
		event.registerEntityRenderer(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get(), TheQueenOfHatredRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.MAGIC_NORMAL_STAR.get(), MagicStarRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.MAGIC_HOMING_STAR.get(), MagicStarRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.MAGIC_BURST_STAR.get(), MagicStarRenderer::new);
	}
}
