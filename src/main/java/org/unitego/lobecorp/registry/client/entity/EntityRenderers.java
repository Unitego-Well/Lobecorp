package org.unitego.lobecorp.registry.client.entity;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.client.entity.abnormalitie.StandInAbnormalityRenderer;
import org.unitego.lobecorp.client.entity.renderer.FacilityEmployeeRenderer;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.geckolib.renderer.GeoEntityRenderer;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.entity.model.EntityGeoModel;
import org.unitego.lobecorp.client.entity.ordeal.violet.renderer.VioletOrdealRenderer;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.renderer.TheQueenOfHatredRenderer;
import org.unitego.lobecorp.client.entity.ordeal.indigo.renderer.SweeperRenderer;
import org.unitego.lobecorp.client.entity.projectile.renderer.MagicStarRenderer;
import org.unitego.lobecorp.client.entity.renderer.EntityCorpseRenderer;
import org.unitego.lobecorp.client.entity.renderer.AbnormalityEggShellRenderer;
import org.unitego.lobecorp.registry.world.entity.AbnormalitieEntityTypes;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.entity.OrdealEntityTypes;
import org.unitego.lobecorp.world.entity.projectile.LoveAndHateStar;

public interface EntityRenderers {
	public static void onRegister(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(AbnormalitieEntityTypes.STAND_IN_ABNORMALITY.get(), StandInAbnormalityRenderer::new);
		for (var holder : AbnormalitieEntityTypes.CATALOG_STAND_INS.values()) {
			event.registerEntityRenderer(holder.get(), StandInAbnormalityRenderer::new);
		}
		event.registerEntityRenderer(LcEntityTypes.FACILITY_EMPLOYEE.get(), FacilityEmployeeRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.TRAINING_RABBITS.get(),
				context -> new GeoEntityRenderer<>(context, new EntityGeoModel<>(Identifier.parse("ego_abnormalities:entity/training_rabbits"))));
		event.registerEntityRenderer(OrdealEntityTypes.FRUIT_OF_UNDERSTANDING.get(),
				context -> VioletOrdealRenderer.withGlow(context, new EntityGeoModel<>(Lobecorp.id("entity/fruit_of_understanding"))));
		event.registerEntityRenderer(OrdealEntityTypes.GRANT_US_LOVE.get(),
				context -> VioletOrdealRenderer.withGlow(context, new EntityGeoModel<>(Lobecorp.id("entity/grant_us_love"))));
		event.registerEntityRenderer(AbnormalitieEntityTypes.THE_QUEEN_OF_HATRED.get(), TheQueenOfHatredRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.MAGIC_NORMAL_STAR.get(), MagicStarRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.MAGIC_HOMING_STAR.get(), MagicStarRenderer::new);
		event.registerEntityRenderer(AbnormalitieEntityTypes.MAGIC_BURST_STAR.get(), MagicStarRenderer::new);
		event.registerEntityRenderer(OrdealEntityTypes.SWEEPER.get(), SweeperRenderer::new);
		event.registerEntityRenderer(LcEntityTypes.ENTITY_CORPSE.get(), EntityCorpseRenderer::new);
		event.registerEntityRenderer(LcEntityTypes.ABNORMALITY_EGG_SHELL.get(), AbnormalityEggShellRenderer::new);
		event.registerEntityRenderer(LcEntityTypes.LOVE_AND_HATE_STAR.get(),
				context -> new ThrownItemRenderer<>(context, LoveAndHateStar.SIZE, true));
	}
}
