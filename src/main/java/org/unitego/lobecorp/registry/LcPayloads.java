package org.unitego.lobecorp.registry;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jspecify.annotations.NonNull;
import org.unitego.lobecorp.network.HitboxDebugSubscriptionPayload;
import org.unitego.lobecorp.network.IToPayload;
import org.unitego.lobecorp.network.tc.*;
import org.unitego.lobecorp.network.tc.animation.LcAnimationContentPayload;
import org.unitego.lobecorp.network.ts.animation.LcAnimationContentRequestPayload;
import org.unitego.lobecorp.network.tc.animation.LcAnimationRemovePayload;
import org.unitego.lobecorp.network.tc.animation.LcAnimationStatePayload;
import org.unitego.lobecorp.network.tc.attachment.LcAttachmentStatePayload;
import org.unitego.lobecorp.network.tc.containment.ContainmentStationPayload;
import org.unitego.lobecorp.network.tc.containment.ContainmentWorkStatePayload;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;
import org.unitego.lobecorp.network.tc.damage.PlayerDamageFilterPayload;
import org.unitego.lobecorp.network.tc.encounter.EncounterStatePayload;
import org.unitego.lobecorp.network.tc.weapon.MagicBulletCutPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.MimicryEffectPayload;
import org.unitego.lobecorp.network.tc.weapon.SolemnShotPayload;
import org.unitego.lobecorp.network.tc.horde.HordeStatePayload;
import org.unitego.lobecorp.network.tc.text.TextParticleStatePayload;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntityEventPayload;
import org.unitego.lobecorp.network.tc.virtualentity.VirtualEntityStatePayload;
import org.unitego.lobecorp.network.ts.ConductorCommandPayload;
import org.unitego.lobecorp.network.ts.ConductorViewPayload;
import org.unitego.lobecorp.network.ts.containment.ContainmentStationActionPayload;
import org.unitego.lobecorp.network.ts.containment.ContainmentWorkInputPayload;
import org.unitego.lobecorp.network.ts.damage.DamageActionPayload;
import org.unitego.lobecorp.network.ts.ComprehensionAttackPayload;
import org.unitego.lobecorp.network.ts.encounter.EncounterSkipPayload;
import org.unitego.lobecorp.network.ts.horde.HordeSnapshotRequestPayload;
import org.unitego.lobecorp.network.ts.item.ItemOperationPayload;

public interface LcPayloads {
	/// 当前客户端载荷协议版本。
	String NETWORK_VERSION = "67";

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar(NETWORK_VERSION);
		server(registrar);
		client(registrar);
		clientAndServer(registrar);
	}

	private static void server(PayloadRegistrar registrar) {
		playToServer(registrar, ItemOperationPayload.TYPE, ItemOperationPayload.STREAM_CODEC);
		playToServer(registrar, DamageActionPayload.TYPE, DamageActionPayload.STREAM_CODEC);
		playToServer(registrar, ComprehensionAttackPayload.TYPE, ComprehensionAttackPayload.STREAM_CODEC);
		playToServer(registrar, ConductorCommandPayload.TYPE, ConductorCommandPayload.STREAM_CODEC);
		playToServer(registrar, ConductorViewPayload.TYPE, ConductorViewPayload.STREAM_CODEC);
		playToServer(registrar, HordeSnapshotRequestPayload.TYPE, HordeSnapshotRequestPayload.STREAM_CODEC);
		playToServer(registrar, LcAnimationContentRequestPayload.TYPE, LcAnimationContentRequestPayload.STREAM_CODEC);
		playToServer(registrar, EncounterSkipPayload.TYPE, EncounterSkipPayload.STREAM_CODEC);
		playToServer(registrar, ContainmentStationActionPayload.TYPE, ContainmentStationActionPayload.STREAM_CODEC);
		playToServer(registrar, ContainmentWorkInputPayload.TYPE, ContainmentWorkInputPayload.STREAM_CODEC);
	}

	private static void client(PayloadRegistrar registrar) {
		playToClient(registrar, MeleeApproachPayload.TYPE, MeleeApproachPayload.STREAM_CODEC);
		playToClient(registrar, ItemOperationResultPayload.TYPE, ItemOperationResultPayload.STREAM_CODEC);
		playToClient(registrar, VirtualEntityEventPayload.TYPE, VirtualEntityEventPayload.STREAM_CODEC);
		playToClient(registrar, VirtualEntityStatePayload.TYPE, VirtualEntityStatePayload.STREAM_CODEC);
		playToClient(registrar, ConductorSnapshotPayload.TYPE, ConductorSnapshotPayload.STREAM_CODEC);
		playToClient(registrar, ConductorEntityDataSyncPayload.TYPE, ConductorEntityDataSyncPayload.STREAM_CODEC);
		playToClient(registrar, EntitySkillDataSyncPayload.TYPE, EntitySkillDataSyncPayload.STREAM_CODEC);
		playToClient(registrar, EntitySkillSyncPayload.TYPE, EntitySkillSyncPayload.STREAM_CODEC);
		playToClient(registrar, EntityStatePayload.TYPE, EntityStatePayload.STREAM_CODEC);
		playToClient(registrar, LcCustomAnimationSettingsSyncPayload.TYPE, LcCustomAnimationSettingsSyncPayload.STREAM_CODEC);
		playToClient(registrar, HitboxCreatePayload.TYPE, HitboxCreatePayload.STREAM_CODEC);
		playToClient(registrar, HitboxUpdatePayload.TYPE, HitboxUpdatePayload.STREAM_CODEC);
		playToClient(registrar, HitboxBindingPayload.TYPE, HitboxBindingPayload.STREAM_CODEC);
		playToClient(registrar, HitboxRemovePayload.TYPE, HitboxRemovePayload.STREAM_CODEC);
		playToClient(registrar, LcAnimationContentPayload.TYPE, LcAnimationContentPayload.STREAM_CODEC);
		playToClient(registrar, LcAnimationStatePayload.TYPE, LcAnimationStatePayload.STREAM_CODEC);
		playToClient(registrar, LcAnimationRemovePayload.TYPE, LcAnimationRemovePayload.STREAM_CODEC);
		playToClient(registrar, LcAttachmentStatePayload.TYPE, LcAttachmentStatePayload.STREAM_CODEC);
		playToClient(registrar, TextParticleStatePayload.TYPE, TextParticleStatePayload.STREAM_CODEC);
		playToClient(registrar, DamageParticlePayload.TYPE, DamageParticlePayload.STREAM_CODEC);
		playToClient(registrar, PlayerDamageFilterPayload.TYPE, PlayerDamageFilterPayload.STREAM_CODEC);
		playToClient(registrar, HordeStatePayload.TYPE, HordeStatePayload.STREAM_CODEC);
		playToClient(registrar, EncounterStatePayload.TYPE, EncounterStatePayload.STREAM_CODEC);
		playToClient(registrar, MagicBulletCutPayload.TYPE, MagicBulletCutPayload.STREAM_CODEC);
		playToClient(registrar, MimicryEffectPayload.TYPE, MimicryEffectPayload.STREAM_CODEC);
		playToClient(registrar, SolemnShotPayload.TYPE, SolemnShotPayload.STREAM_CODEC);
		playToClient(registrar, CombatPresentationPayload.TYPE, CombatPresentationPayload.STREAM_CODEC);
		playToClient(registrar, QueenSkillEffectPayload.TYPE, QueenSkillEffectPayload.STREAM_CODEC);
		playToClient(registrar, QueenCalloutPayload.TYPE, QueenCalloutPayload.STREAM_CODEC);
		playToClient(registrar, SpacetimeRiftPayload.TYPE, SpacetimeRiftPayload.STREAM_CODEC);
		playToClient(registrar, WarpAnchorRiftPayload.TYPE, WarpAnchorRiftPayload.STREAM_CODEC);
		playToClient(registrar, ContainmentStationPayload.TYPE, ContainmentStationPayload.STREAM_CODEC);
		playToClient(registrar, ContainmentWorkStatePayload.TYPE, ContainmentWorkStatePayload.STREAM_CODEC);
	}

	private static void clientAndServer(PayloadRegistrar registrar) {
		playBidirectional(registrar, HitboxDebugSubscriptionPayload.TYPE, HitboxDebugSubscriptionPayload.STREAM_CODEC);
	}

	private static <T extends IToPayload> @NonNull PayloadRegistrar playToServer(
			PayloadRegistrar registrar, CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		return registrar.playToServer(type, codec, IToPayload::handle);
	}

	private static <T extends IToPayload> @NonNull PayloadRegistrar playToClient(
			PayloadRegistrar registrar, CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		return registrar.playToClient(type, codec, IToPayload::handle);
	}

	private static <T extends IToPayload> @NonNull PayloadRegistrar playBidirectional(
			PayloadRegistrar registrar, CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		return registrar.playBidirectional(type, codec, IToPayload::handle);
	}
}
