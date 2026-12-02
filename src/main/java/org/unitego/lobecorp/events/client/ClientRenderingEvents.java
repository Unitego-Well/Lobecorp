package org.unitego.lobecorp.events.client;

import com.geckolib.event.entity.CompileEntityRenderStateEvent;
import com.geckolib.event.replacedentity.CompileReplacedEntityRenderStateEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.animation.LcAnimationDisplays;
import org.unitego.lobecorp.client.conductor.render.ConductorRendering;
import org.unitego.lobecorp.client.containment.ContainmentTargetRendering;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupAtmosphere;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupCinematic;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupSky;
import org.unitego.lobecorp.client.horde.HordeRendering;
import org.unitego.lobecorp.client.hud.RuntimeOverlayHud;
import org.unitego.lobecorp.client.item.weapon.MagicBulletTrail;
import org.unitego.lobecorp.client.item.weapon.MimicryWeaponTrail;
import org.unitego.lobecorp.client.particle.EntityForegroundParticles;
import org.unitego.lobecorp.client.render.IrisRenderBridge;
import org.unitego.lobecorp.client.render.pit.PitRendering;
import org.unitego.lobecorp.client.virtualentity.VirtualEntityRenderDispatcher;
import org.unitego.lobecorp.client.visual.camera.CameraControl;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class ClientRenderingEvents {
	@SubscribeEvent
	public static void onGeoEntityState(CompileEntityRenderStateEvent<?, ?> event) {
		PitRendering.extractEntity(event.getAnimatable(), event.getRenderState());
	}

	@SubscribeEvent
	public static void onGeoReplacedEntityState(CompileReplacedEntityRenderStateEvent<?, ?, ?> event) {
		PitRendering.extractEntity(event.getReplacedEntity(), event.getRenderState());
	}

	@SubscribeEvent
	public static void onNameTag(RenderNameTagEvent.CanRender event) {
		ConductorRendering.onNameTag(event);
	}

	@SubscribeEvent
	public static void onExtract(ExtractLevelRenderStateEvent event) {
		LcAnimationDisplays.beginFrame();
		ConductorRendering.onExtract(event);
		ContainmentTargetRendering.extract(event);
		LcAnimationDisplays.onExtract(event);
		VirtualEntityRenderDispatcher.extract(event);
		PitRendering.extract(event);
		MagicBulletTrail.extract(event);
		MimicryWeaponTrail.extract(event);
		HordeRendering.extract(event);
		if (!Minecraft.getInstance().isPaused()) {
			MidnightCleanupAtmosphere.extract(event.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		} else {
			MidnightCleanupAtmosphere.extract(0);
		}
		MidnightCleanupSky.extract(event);
	}

	@SubscribeEvent
	public static void onCustomGeometry(SubmitCustomGeometryEvent event) {
		ConductorRendering.onCustomGeometry(event);
		ContainmentTargetRendering.submit(event);
		LcAnimationDisplays.onSubmit(event);
		VirtualEntityRenderDispatcher.submit(event);
		HordeRendering.submit(event);
	}

	@SubscribeEvent
	public static void onHordeFog(ViewportEvent.ComputeFogColor event) {
		MidnightCleanupSky.fog(event);
	}

	@SubscribeEvent
	public static void onHordeSky(RenderLevelStageEvent.AfterSky event) {
		MidnightCleanupSky.draw(event, false);
	}

	@SubscribeEvent
	public static void onHordeShaderSky(RenderLevelStageEvent.AfterLevel event) {
		MidnightCleanupSky.draw(event, true);
		EntityForegroundParticles.renderAfterLevel(event.getModelViewMatrix());
		if (IrisRenderBridge.active()) {
			PitRendering.render(event.getModelViewMatrix());
			MagicBulletTrail.render(event.getModelViewMatrix());
			MimicryWeaponTrail.render(event.getModelViewMatrix());
		}
	}

	@SubscribeEvent
	public static void onHordeWorld(RenderLevelStageEvent.AfterOpaqueFeatures event) {
		HordeRendering.render(event);
	}

	@SubscribeEvent
	public static void onOpaqueBlocks(RenderLevelStageEvent.AfterOpaqueBlocks event) {
		EntityForegroundParticles.captureTerrainDepth();
	}

	@SubscribeEvent
	public static void onTranslucentFeatures(RenderLevelStageEvent.AfterTranslucentFeatures event) {
		EntityForegroundParticles.renderWorldStage();
		if (!IrisRenderBridge.active()) {
			PitRendering.render(null);
			MagicBulletTrail.render(null);
			MimicryWeaponTrail.render(null);
		}
	}

	@SubscribeEvent
	public static void onHand(RenderHandEvent event) {
		ConductorRendering.onHand(event);
	}

	/// 演出机位接管总 GUI 入口，保留演出字幕的绘制。
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onGuiPre(RenderGuiEvent.Pre event) {
		if (CameraControl.hidesGameplay()) {
			MidnightCleanupCinematic.render(event.getGuiGraphics());
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onGui(RenderGuiEvent.Post event) {
		if (Minecraft.getInstance().level != null) {
			ConductorRendering.onGui(event.getGuiGraphics());
		}

		RuntimeOverlayHud.render(event);
		MidnightCleanupCinematic.render(event.getGuiGraphics());
	}
}
