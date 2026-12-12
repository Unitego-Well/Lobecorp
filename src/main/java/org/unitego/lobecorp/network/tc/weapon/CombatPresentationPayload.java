package org.unitego.lobecorp.network.tc.weapon;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.particle.weapon.CombatPresentation;
import org.unitego.lobecorp.config.ConductorRules;
import org.unitego.lobecorp.conductor.world.ConductorView;
import org.unitego.lobecorp.network.tc.IToClientPayload;

public record CombatPresentationPayload(ResourceKey<Level> dimension, Kind kind, Vec3 position, Vec3 extent, long subject, boolean audible)
		implements IToClientPayload {
	public static final Type<CombatPresentationPayload> TYPE = new Type<>(Lobecorp.id("combat_presentation"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CombatPresentationPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceKey.streamCodec(Registries.DIMENSION), CombatPresentationPayload::dimension,
			ByteBufCodecs.STRING_UTF8.map(Kind::valueOf, Kind::name), CombatPresentationPayload::kind,
			Vec3.STREAM_CODEC, CombatPresentationPayload::position,
			Vec3.STREAM_CODEC, CombatPresentationPayload::extent,
			ByteBufCodecs.VAR_LONG, CombatPresentationPayload::subject,
			ByteBufCodecs.BOOL, CombatPresentationPayload::audible,
			CombatPresentationPayload::new);

	public static void send(ServerLevel level, Kind kind, Vec3 position) {
		send(level, kind, position, Vec3.ZERO, 0);
	}

	public static void send(ServerLevel level, Kind kind, Vec3 position, int subject) {
		send(level, kind, position, Vec3.ZERO, subject);
	}

	public static void send(ServerLevel level, Kind kind, Vec3 position, Vec3 extent, int subject) {
		send(level, kind, position, extent, subject, true);
	}

	public static void send(ServerLevel level, Kind kind, Vec3 position, Vec3 extent, int subject, boolean audible) {
		var payload = new CombatPresentationPayload(level.dimension(), kind, position, extent, subject, audible);
		for (var player : level.players()) {
			if (payload.reaches(player)) {
				PacketDistributor.sendToPlayer(player, payload);
			}
		}
	}

	private boolean reaches(ServerPlayer player) {
		double range = receptionRange(kind, audible);
		if (player.distanceToSqr(position) <= range * range || ConductorView.observes(player, position)) {
			return true;
		}
		if (kind == Kind.WARDEN_FIRE) {
			var direction = extent.normalize();
			for (int step = 1; step < sonicSteps(extent); step++) {
				var sample = position.add(direction.scale(step));
				if (withinParticleRange(player.position(), sample) || ConductorView.observes(player, sample)) {
					return true;
				}
			}
		}
		return false;
	}

	static double receptionRange(Kind kind, boolean audible) {
		if (!audible) {
			return 32;
		}
		return switch (kind) {
			case WARDEN_CHARGE, WARDEN_FIRE, SWEEPER_TAKEOFF -> 48;
			case SWEEPER_LAND -> 64;
			default -> 32;
		};
	}

	public static boolean withinParticleRange(Vec3 observer, Vec3 position) {
		return observer.distanceToSqr(position) <= 32 * 32;
	}

	public static int sonicSteps(Vec3 extent) {
		return Math.min(64, (int) Math.floor(extent.length()) + ConductorRules.WARDEN_SONIC_PARTICLE_EXTENSION);
	}

	public static void sendShotBoundary(ServerLevel level, long id, Vec3 start, Vec3 end, boolean terminal) {
		var payload = new CombatPresentationPayload(level.dimension(), terminal ? Kind.SHOT_END : Kind.REMOTE_SHOT_START,
				start, end.subtract(start), id, false);
		for (var player : level.players()) {
			if (terminal && withinParticleRange(player.position(), end)
					|| ConductorView.observes(player, start) || ConductorView.observes(player, end)) {
				PacketDistributor.sendToPlayer(player, payload);
			}
		}
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		if (player.level() instanceof ClientLevel level && level.dimension().equals(dimension)
				&& position.isFinite() && extent.isFinite()) {
			CombatPresentation.play(level, this);
		}
	}

	public enum Kind {
		REMOTE_SHOT_START, SHOT_END, PARADISE_STRIKE, SOLEMN_IMPACT, WARDEN_CHARGE, WARDEN_FIRE, BREEZE_CHARGE, BREEZE_FIRE,
		SWEEPER_STRIKE, SWEEPER_SWEEP_BLOOD, SWEEPER_SWEEP_ITEM, SWEEPER_STEP, SWEEPER_TAKEOFF, SWEEPER_LAND,
		WORK_CUE, RANGED_FIRE, FRUIT_STEP, FRUIT_BURST, FRUIT_DEATH
	}
}
