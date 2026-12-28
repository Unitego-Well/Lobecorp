package org.unitego.lobecorp.events.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.client.damage.DamageActionReports;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.client.animation.player.LcPlayerAnimationRuntime;
import org.unitego.lobecorp.client.animation.player.LcClientHeldWeaponAnimations;
import org.unitego.lobecorp.client.attachment.LcClientAttachments;
import org.unitego.lobecorp.client.conductor.ConductorClient;
import org.unitego.lobecorp.client.conductor.ConductorControls;
import org.unitego.lobecorp.client.encounter.EncounterClient;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupAmbient;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupAtmosphere;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupCinematic;
import org.unitego.lobecorp.client.encounter.midnightcleanup.MidnightCleanupMusic;
import org.unitego.lobecorp.client.entity.renderer.EntityCorpseRenderer;
import org.unitego.lobecorp.client.hitbox.ClientHitboxDebugSubscription;
import org.unitego.lobecorp.client.horde.HordeClient;
import org.unitego.lobecorp.client.horde.HordeGpuRenderer;
import org.unitego.lobecorp.client.horde.HordeGroundCache;
import org.unitego.lobecorp.client.horde.HordeMeshCache;
import org.unitego.lobecorp.client.hud.HudLayerManager;
import org.unitego.lobecorp.client.containment.ContainmentClient;
import org.unitego.lobecorp.client.hud.PlayerStatusHud;
import org.unitego.lobecorp.client.hud.TopLeftHud;
import org.unitego.lobecorp.client.hud.filter.DamageFilter;
import org.unitego.lobecorp.client.hud.filter.RationalityFilter;
import org.unitego.lobecorp.client.item.operation.ItemOperationInput;
import org.unitego.lobecorp.client.item.weapon.MagicBulletTrail;
import org.unitego.lobecorp.client.item.weapon.MimicryCombatEffects;
import org.unitego.lobecorp.client.item.weapon.MimicryWeaponTrail;
import org.unitego.lobecorp.client.render.pit.PitRendering;
import org.unitego.lobecorp.client.render.pit.PitTerrainMask;
import org.unitego.lobecorp.client.particle.EntityForegroundParticles;
import org.unitego.lobecorp.client.particle.weapon.CombatPresentation;
import org.unitego.lobecorp.client.item.CannedEnkephalinSounds;
import org.unitego.lobecorp.client.particle.screen.ScreenParticles;
import org.unitego.lobecorp.client.entity.abnormalitie.the_queen_of_hatred.QueenCalloutPlayback;
import org.unitego.lobecorp.client.window.SubWindowManager;
import org.unitego.seedoflight.client.particle.text.TextParticleClient;
import org.unitego.lobecorp.client.photon.performance.PhotonFrameCapture;
import org.unitego.lobecorp.client.photon.runtime.PhotonOwnedEffectResources;
import org.unitego.lobecorp.client.photon.runtime.QueenBeamEffects;
import org.unitego.lobecorp.client.photon.runtime.QueenSkillEffects;
import org.unitego.lobecorp.client.photon.playback.WarpAnchorRiftPlayback;
import org.unitego.lobecorp.client.photon.runtime.creation.PhotonRuntimeFactory;
import org.unitego.lobecorp.client.visual.camera.CameraControl;
import org.unitego.lobecorp.client.visual.input.PlayerInteractionControl;
import org.unitego.lobecorp.config.client.HordeVisualConfig;
import org.unitego.lobecorp.event.EntitySkillEvent;
import org.unitego.lobecorp.event.client.ClientLeftClickAttackEvent;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.entity.skill.MeleeControlUtil;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupOpening;
import org.unitego.lobecorp.world.effect.StunMobEffect;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.unitego.lobecorp.network.ts.ComprehensionAttackPayload;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;
import org.unitego.lobecorp.world.entity.EntityCorpse;
import org.unitego.lobecorp.world.item.animation.LcAttachedItems;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class ClientRuntimeEvents {
	private static double landingAt = Double.NEGATIVE_INFINITY;
	private static float landingPower;
	private static ResourceKey<Level> landingDimension;

	@SubscribeEvent
	public static void onSelectMusic(SelectMusicEvent event) {
		if (MidnightCleanupMusic.active()) {
			event.overrideMusic(null);
		}
	}

	@SubscribeEvent
	public static void onGroundChunkLoad(ChunkEvent.Load event) {
		if (event.getLevel() == Minecraft.getInstance().level) {
			var position = event.getChunk().getPos();
			HordeGroundCache.invalidateChunk(position.x(), position.z());
		}
	}

	@SubscribeEvent
	public static void onGroundChunkUnload(ChunkEvent.Unload event) {
		if (event.getLevel() == Minecraft.getInstance().level) {
			var position = event.getChunk().getPos();
			VirtualEntities.unload(Minecraft.getInstance().level, position);
			HordeGroundCache.invalidateChunk(position.x(), position.z());
		}
	}

	public static void onSweeperLanding(ClientLevel level, Vec3 position) {
		var minecraft = Minecraft.getInstance();
		if (minecraft.level != level || !HordeVisualConfig.LANDING_SHAKE.get()) {
			return;
		}
		var camera = minecraft.gameRenderer.getMainCamera();
		if (!camera.isInitialized()) {
			return;
		}
		double distance = camera.position().distanceTo(position);
		float power = (float) Math.clamp(1 - distance / HordeVisualConfig.LANDING_SHAKE_RANGE.get(), 0, 1);
		if (power <= 0) {
			return;
		}
		double now = minecraft.level.getGameTime();
		float remaining = landingDimension == minecraft.level.dimension()
				? landingPower * (float) Math.clamp(1 - (now - landingAt) / 6, 0, 1) : 0;
		landingPower = Math.max(remaining, power);
		landingAt = now;
		landingDimension = minecraft.level.dimension();
	}

	@SubscribeEvent
	public static void onSweeperCameraAngles(ViewportEvent.ComputeCameraAngles event) {
		CameraControl.angles(event);
		MimicryCombatEffects.applyCameraShake(event);
		QueenSkillEffects.applyCameraShake(event);

		var minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		float partial = (float) event.getPartialTick();
		double now = minecraft.level.getGameTime() + partial;
		float scale = HordeVisualConfig.SHAKE_STRENGTH.get().floatValue();
		float wave = HordeVisualConfig.EVENT_SHAKE.get() ? MidnightCleanupAmbient.shakeStrength(partial) : 0;
		double age = now - landingAt;
		float impact = HordeVisualConfig.LANDING_SHAKE.get() && landingDimension == minecraft.level.dimension()
				&& age >= 0 ? landingPower * (float) Math.clamp(1 - age / 6, 0, 1) * scale : 0;
		if (wave <= 0 && impact <= 0) {
			return;
		}
		double hitAge = impact > 0 ? age : 0;
		float cap = 0.8F * scale;
		event.setPitch(event.getPitch() + Math.clamp((float) Math.sin(now * 2.2) * 0.2F * wave
				+ (float) Math.sin(hitAge * 2.8) * 0.8F * impact, -cap, cap));
		event.setYaw(event.getYaw() + Math.clamp((float) Math.sin(now * 1.5) * 0.1F * wave
				+ (float) Math.sin(hitAge * 2.1) * 0.2F * impact, -cap, cap));
		event.setRoll(event.getRoll() + Math.clamp((float) Math.sin(now * 1.8) * 0.35F * wave
				+ (float) Math.sin(hitAge * 2.5) * 0.4F * impact, -cap, cap));
	}


	@SubscribeEvent
	public static void onClientLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
		ClientHitboxDebugSubscription.clear();
		HordeClient.clear();
		clearHud();
		ScreenParticles.clear();
		TextParticleClient.clear();
		QueenCalloutPlayback.clear();
		LcAttachments.clearClientWorlds();
		LcAttachedItems.clearClientWorlds();
		LcClientAttachments.clear();
		LcPlayerAnimationRuntime.clear();
		LcClientAnimations.clear();
		MimicryWeaponTrail.clear();
		MimicryCombatEffects.clear();
		QueenBeamEffects.clear();
		QueenSkillEffects.clear();
		PhotonRuntimeFactory.invalidateWorld();
	}

	@SubscribeEvent
	public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		ClientHitboxDebugSubscription.clear();
		landingAt = Double.NEGATIVE_INFINITY;
		landingPower = 0;
		landingDimension = null;
		HordeClient.clear();
		clearHud();
		ScreenParticles.clear();
		TextParticleClient.clear();
		QueenCalloutPlayback.clear();
		LcAttachments.clearClientWorlds();
		LcAttachedItems.clearClientWorlds();
		LcClientAttachments.clear();
		LcPlayerAnimationRuntime.clear();
		LcClientAnimations.clear();
		ConductorControls.clearSession();
		CameraControl.clear();
		PlayerInteractionControl.clear();
		MimicryWeaponTrail.clear();
		MimicryCombatEffects.clear();
		QueenBeamEffects.clear();
		QueenSkillEffects.clear();
		PhotonRuntimeFactory.invalidateWorld();
		PhotonFrameCapture.cancel();
	}

	@SubscribeEvent
	public static void onClientLevelUnload(LevelEvent.Unload event) {
		if (event.getLevel() instanceof ClientLevel level) {
			CannedEnkephalinSounds.clear();
			CombatPresentation.clearShotHistory();
			ClientHitboxDebugSubscription.unload(level);
			EntityForegroundParticles.clear();
			HordeClient.clear();
		}
		if (event.getLevel().isClientSide()) {
			ConductorControls.clearSession();
			CameraControl.clear();
			PlayerInteractionControl.clear();
		}

		if (event.getLevel() instanceof ClientLevel level) {
			clearHud();
			PitRendering.clear();
			MagicBulletTrail.clear();
			ScreenParticles.clear();
			TextParticleClient.clear();
			QueenCalloutPlayback.clear();
			LcClientAnimations.clearWorld();
			MimicryWeaponTrail.clear();
		MimicryCombatEffects.clear();
			QueenBeamEffects.clear();
			QueenSkillEffects.clear();
			WarpAnchorRiftPlayback.clear();
			PhotonRuntimeFactory.invalidateWorld();
			LcAttachments.clear(level);
			LcAttachedItems.clear(level);
			LcClientAttachments.clear();
			LcPlayerAnimationRuntime.clear();
		}
	}

	@SubscribeEvent
	public static void onCorpseLeaveLevel(EntityLeaveLevelEvent event) {
		if (event.getLevel().isClientSide() && event.getEntity() instanceof EntityCorpse<?> corpse) {
			EntityCorpseRenderer.forget(corpse);
		}
	}

	@SubscribeEvent
	public static void onGameShuttingDown(GameShuttingDownEvent event) {
		QueenCalloutPlayback.clear();
		SubWindowManager.stop();
		EntityForegroundParticles.clear();
		PitTerrainMask.close();
		HordeGpuRenderer.clear();
		HordeGpuRenderer.clearModels();
		HordeMeshCache.clear();
		PhotonOwnedEffectResources.closePreparation();
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onVisualFrameEnd(RenderFrameEvent.Post event) {
		MidnightCleanupAtmosphere.frameEnd();
		PhotonRuntimeFactory.onFrameEnd();
		QueenCalloutPlayback.syncWindows();
		SubWindowManager.render();
	}

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		ClientHitboxDebugSubscription.tick(Minecraft.getInstance());
		ContainmentClient.tick();
		LcClientAnimations.retryPendingContent();
		DamageActionReports.digging();
		ItemOperationInput.tick();
		PhotonRuntimeFactory.onTick();
		var level = Minecraft.getInstance().level;
		if (level != null) {
			LcAttachments.tick(level);
			if (!Minecraft.getInstance().isPaused()) {
				PitRendering.tick(level);
				VirtualEntities.tick(level);
				VirtualEntities.updateAttachments(level);
				VirtualEntities.finishTick(level);
				CombatPresentation.tick(level);
				CannedEnkephalinSounds.tick(level);
			}
		}

		LcPlayerAnimationRuntime.tick();
		if (!Minecraft.getInstance().isPaused()) {
			LcClientHeldWeaponAnimations.tick();
		}
		ScreenParticles.tick();
		DamageFilter.INSTANCE.tick();
		RationalityFilter.INSTANCE.tick();
		ConductorClient.tick();
		ConductorControls.onTick(event);
		MimicryWeaponTrail.tick();
		MimicryCombatEffects.tick();
		QueenBeamEffects.tick();
		QueenSkillEffects.tick();
		QueenCalloutPlayback.tick();
		MidnightCleanupCinematic.tick();
		HordeClient.tick();
		EncounterClient.tick();
		MidnightCleanupAmbient.tick();
	}

	@SubscribeEvent
	public static void onCinematicFov(ViewportEvent.ComputeFov event) {
		CameraControl.fov(event);
	}

	@SubscribeEvent
	public static void onFovModifier(ComputeFovModifierEvent event) {
		var player = event.getPlayer();
		var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		float walking = player.getAbilities().getWalkingSpeed();
		var cinematic = MidnightCleanupOpening.speedModifierId();
		var melee = MeleeControlUtil.speedModifierId();
		if (speed == null || walking == 0 || !speed.hasModifier(cinematic) && !speed.hasModifier(melee)) {
			return;
		}

		var unlocked = new AttributeInstance(Attributes.MOVEMENT_SPEED, _ -> {
		});
		unlocked.replaceFrom(speed);
		unlocked.removeModifier(cinematic);
		unlocked.removeModifier(melee);
		float actualFactor = ((float) speed.getValue() / walking + 1) / 2;
		float unlockedFactor = ((float) unlocked.getValue() / walking + 1) / 2;
		float corrected = event.getFovModifier() * unlockedFactor / actualFactor;
		float delta = Mth.lerp(event.getFovScale(), 1, corrected)
				- Mth.lerp(event.getFovScale(), 1, event.getFovModifier());
		event.setNewFovModifier(event.getNewFovModifier() + delta);
	}

	@SubscribeEvent
	public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
		if (PlayerInteractionControl.turnBlocked()) {
			// 原版按(sensitivity*0.6F+0.2F)的三次方缩放输入，抵消常数后实际转向为零。
			event.setMouseSensitivity(-0.2F / (double) 0.6F);
			event.setCinematicCameraEnabled(false);
		}
	}

	@SubscribeEvent
	public static void onMovement(MovementInputUpdateEvent event) {
		ConductorControls.onMovement(event);
	}

	@SubscribeEvent
	public static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
		ConductorControls.onGuiLayer(event);
	}

	@SubscribeEvent
	public static void onScroll(InputEvent.MouseScrollingEvent event) {
		ConductorControls.onScroll(event);
	}

	@SubscribeEvent
	public static void onMouse(InputEvent.MouseButton.Pre event) {
		ConductorControls.onMouse(event);
	}

	@SubscribeEvent
	public static void onInteractionKeyMapping(InputEvent.InteractionKeyMappingTriggered event) {
		if (Minecraft.getInstance().player != null && event.isAttack()
				&& ResourceBreakUtil.preventsCombat(Minecraft.getInstance().player)) {
			event.setCanceled(true);
			event.setSwingHand(false);
			return;
		}

		var minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		var hit = minecraft.hitResult;
		boolean block = hit != null && hit.getType() == HitResult.Type.BLOCK;
		boolean weaponAttack = player != null && !player.isSpectator() && EgoWeaponUtil.attackReplacesMining(player);
		if (!event.isCanceled() && event.isAttack() && player != null && !player.isSpectator()
				&& !StunMobEffect.preventsActions(player) && (weaponAttack || hit != null && !block)) {
			var attack = NeoForge.EVENT_BUS.post(new ClientLeftClickAttackEvent(player));
			if (attack.isVanillaAttackConsumed()) {
				event.setCanceled(true);
				event.setSwingHand(false);
			}
		}
		if (event.isAttack() && block && weaponAttack) {
			event.setCanceled(true);
			event.setSwingHand(false);
			if (minecraft.gameMode != null) {
				minecraft.gameMode.stopDestroyBlock();
			}
		}
		if (ItemOperationInput.use(event.isUseItem())) {
			event.setCanceled(true);
			event.setSwingHand(false);
		}
		DamageActionReports.attackMiss(event.isAttack());

		if (minecraft.player == null || !StunMobEffect.preventsActions(minecraft.player)
				|| !event.isAttack() && !event.isUseItem()) {
			return;
		}

		event.setCanceled(true);
		event.setSwingHand(false);

		if (event.isAttack() && minecraft.gameMode != null) {
			minecraft.gameMode.stopDestroyBlock();
		}
	}

	@SubscribeEvent
	public static void onLeftClickAttack(ClientLeftClickAttackEvent event) {
		var hit = Minecraft.getInstance().hitResult;
		if (hit != null && hit.getType() != HitResult.Type.BLOCK) {
			for (var entity : VirtualEntities.attachedTo(event.player())) {
				if (entity instanceof ComprehensionBack && !entity.isRemoved()) {
					ClientPacketDistributor.sendToServer(ComprehensionAttackPayload.INSTANCE);
					break;
				}
			}
		}
		if (ItemOperationInput.attack()) {
			event.consumeVanillaAttack();
		}
	}

	@SubscribeEvent
	public static void onQueenSkillStarted(EntitySkillEvent.Started event) {
		QueenSkillEffects.onSkillStarted(event);
	}

	@SubscribeEvent
	public static void onQueenSkillActivated(EntitySkillEvent.Activated event) {
		QueenSkillEffects.onSkillActivated(event);
	}

	@SubscribeEvent
	public static void onQueenSkillCompleted(EntitySkillEvent.Completed event) {
		QueenSkillEffects.onSkillEnded(event);
	}

	@SubscribeEvent
	public static void onQueenSkillCancelled(EntitySkillEvent.Cancelled event) {
		QueenSkillEffects.onSkillEnded(event);
	}

	/// 清理所有 HUD 会话状态；管理器只保留指挥家等 LDLib2 消费者。
	private static void clearHud() {
		landingAt = Double.NEGATIVE_INFINITY;
		landingPower = 0;
		landingDimension = null;
		HudLayerManager.INSTANCE.clear();
		PlayerStatusHud.INSTANCE.clear();
		TopLeftHud.INSTANCE.clear();
		DamageFilter.INSTANCE.resetSession();
		RationalityFilter.INSTANCE.resetSession();
	}
}
