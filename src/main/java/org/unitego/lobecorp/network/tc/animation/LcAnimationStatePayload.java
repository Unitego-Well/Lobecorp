package org.unitego.lobecorp.network.tc.animation;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.LcAnimationTransitionSettings;
import org.unitego.lobecorp.animation.behavior.LcRootMotion;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.player.LcPlayerAnimationPolicy;
import org.unitego.lobecorp.animation.resource.LcAnimationContent;
import org.unitego.lobecorp.animation.runtime.LcAnimationClock;
import org.unitego.lobecorp.animation.runtime.LcAnimationSnapshot;
import org.unitego.lobecorp.animation.runtime.LcHeldItemTrack;
import org.unitego.lobecorp.client.animation.LcClientAnimations;
import org.unitego.lobecorp.network.LcWireEnums;
import org.unitego.lobecorp.network.tc.IToClientPayload;
import org.unitego.seedoflight.api.animation.pose.LcAnimationClip.Channel;
import org.unitego.seedoflight.api.animation.pose.LcSkeletalPose;
import org.unitego.seedoflight.api.transform.LcTransform;

/// 数值帧只引用已分块传输的内容版本，不重复携带模型与动画文本。
public record LcAnimationStatePayload(UUID instanceId, int fields, int ownerEntityId, @Nullable Identifier definitionId,
                                      @Nullable Identifier modelId, @Nullable Identifier animationId, boolean entityTransform,
                                      String contentVersion, String animationName, double timeSeconds,
                                      double speed, boolean paused, boolean stopped,
                                      Map<String, Double> parameters, LcTransform worldTransform,
                                      @Nullable String rootBone,
                                      Set<LcRootMotion.Axis> rootAxes, @Nullable LcPlayerAnimationPolicy playerPolicy,
                                      long serverTick, long playbackRevision, long startedTick, long stoppedTick,
                                      LcAnimationTermination termination,
                                      boolean visualRetirement,
                                      long visualRetirementTick, Set<LcHeldItemTrack> itemTracks,
                                      LcSkeletalPose poseOverrides,
                                      Set<String> removedParameters) implements IToClientPayload {
	private static final int IDENTITY = 1, CLOCK = 2, PARAMETERS = 4, WORLD = 8, ROOT = 16,
			POLICY = 32, RETIREMENT = 64, ITEMS = 128, OVERRIDES = 256, FULL = 511;
	private static final Set<String> CLOCK_QUERIES = Set.of("q.anim_time", "q.delta_time", "q.life_time");
	private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM_CODEC = ByteBufCodecs.registry(Registries.ITEM);
	public static final Type<LcAnimationStatePayload> TYPE = new Type<>(Lobecorp.id("animation_state"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LcAnimationStatePayload> STREAM_CODEC =
			StreamCodec.of(LcAnimationStatePayload::encode, LcAnimationStatePayload::decode);

	public LcAnimationStatePayload {
		parameters = Map.copyOf(parameters);
		rootAxes = Set.copyOf(rootAxes);
		itemTracks = Set.copyOf(itemTracks);
		removedParameters = Set.copyOf(removedParameters);
	}

	public static LcAnimationStatePayload of(LcAnimationSnapshot snapshot) {
		return of(snapshot, FULL, snapshot.parameters(), Set.of());
	}

	public static @Nullable LcAnimationStatePayload delta(LcAnimationSnapshot snapshot, LcAnimationSnapshot previous) {
		int fields = 0;
		if (snapshot.ownerEntityId() != previous.ownerEntityId() || !snapshot.definitionId().equals(previous.definitionId())
				|| snapshot.entityTransform() != previous.entityTransform()
				|| !snapshot.content().version().equals(previous.content().version())) {
			return of(snapshot);
		}

		if (!snapshot.animationName().equals(previous.animationName()) || snapshot.playbackRevision() != previous.playbackRevision()
				|| snapshot.speed() != previous.speed() || snapshot.paused() != previous.paused()
				|| snapshot.stopped() != previous.stopped() || snapshot.startedTick() != previous.startedTick()
				|| snapshot.stoppedTick() != previous.stoppedTick() || snapshot.termination() != previous.termination()) {
			fields |= CLOCK;
		}
		if ((!snapshot.entityTransform() || snapshot.stopped()) && (!snapshot.worldTransform().equals(previous.worldTransform())
				|| snapshot.stopped() && !previous.stopped())) {
			fields |= WORLD;
		}
		if (!Objects.equals(snapshot.rootBone(), previous.rootBone()) || !snapshot.rootAxes().equals(previous.rootAxes())) {
			fields |= ROOT;
		}
		if (!Objects.equals(snapshot.playerPolicy(), previous.playerPolicy())) {
			fields |= POLICY;
		}
		if (snapshot.visualRetirement() != previous.visualRetirement() || snapshot.visualRetirementTick() != previous.visualRetirementTick()) {
			fields |= RETIREMENT;
		}
		if (!snapshot.itemTracks().equals(previous.itemTracks())) {
			fields |= ITEMS;
		}
		if (!snapshot.poseOverrides().equals(previous.poseOverrides())) {
			fields |= OVERRIDES;
		}
		Map<String, Double> changed = new LinkedHashMap<>();
		Set<String> removed = new LinkedHashSet<>();
		if (!snapshot.parameters().equals(previous.parameters())) {
			snapshot.parameters().forEach((name, value) -> {
				if (!CLOCK_QUERIES.contains(name) && !value.equals(previous.parameters().get(name))) {
					changed.put(name, value);
				}
			});
			removed.addAll(previous.parameters().keySet());
			removed.removeAll(snapshot.parameters().keySet());
			removed.removeAll(CLOCK_QUERIES);
			if (!changed.isEmpty() || !removed.isEmpty()) {
				fields |= PARAMETERS;
			}
		}
		return fields == 0 ? null : of(snapshot, fields, changed, removed);
	}

	private static LcAnimationStatePayload of(LcAnimationSnapshot snapshot, int fields,
	                                          Map<String, Double> parameters, Set<String> removed) {
		return new LcAnimationStatePayload(snapshot.instanceId(), fields, snapshot.ownerEntityId(), snapshot.definitionId(),
				snapshot.content().modelId(), snapshot.content().animationId(), snapshot.entityTransform(),
				snapshot.content().version(), snapshot.animationName(), snapshot.timeSeconds(), snapshot.speed(),
				snapshot.paused(), snapshot.stopped(), parameters,
				snapshot.worldTransform(), snapshot.rootBone(), snapshot.rootAxes(),
				snapshot.playerPolicy(), snapshot.serverTick(), snapshot.playbackRevision(), snapshot.startedTick(),
				snapshot.stoppedTick(), snapshot.termination(), snapshot.visualRetirement(),
				snapshot.visualRetirementTick(), snapshot.itemTracks(), snapshot.poseOverrides(), removed);
	}

	private static void encode(RegistryFriendlyByteBuf buffer, LcAnimationStatePayload payload) {
		buffer.writeUUID(payload.instanceId());
		buffer.writeVarInt(payload.fields());
		buffer.writeLong(payload.serverTick());
		if (payload.has(IDENTITY)) {
			buffer.writeVarInt(payload.ownerEntityId());
			Identifier.STREAM_CODEC.encode(buffer, Objects.requireNonNull(payload.definitionId()));
			Identifier.STREAM_CODEC.encode(buffer, Objects.requireNonNull(payload.modelId()));
			Identifier.STREAM_CODEC.encode(buffer, Objects.requireNonNull(payload.animationId()));
			buffer.writeBoolean(payload.entityTransform());
			buffer.writeUtf(payload.contentVersion());
		}
		if (payload.has(CLOCK)) {
			buffer.writeUtf(payload.animationName());
			buffer.writeDouble(payload.timeSeconds());
			buffer.writeDouble(payload.speed());
			buffer.writeBoolean(payload.paused());
			buffer.writeBoolean(payload.stopped());
			buffer.writeLong(payload.playbackRevision());
			buffer.writeLong(payload.startedTick());
			buffer.writeLong(payload.stoppedTick());
			LcWireEnums.TERMINATION.write(buffer, payload.termination());
		}
		if (payload.has(PARAMETERS)) {
			buffer.writeVarInt(payload.parameters().size());
			payload.parameters().forEach((name, value) -> {
				buffer.writeUtf(name);
				buffer.writeDouble(value);
			});
			buffer.writeVarInt(payload.removedParameters().size());
			payload.removedParameters().forEach(buffer::writeUtf);
		}
		if (payload.has(WORLD)) {
			writeTransform(buffer, payload.worldTransform());
		}
		if (payload.has(ROOT)) {
			writeNullable(buffer, payload.rootBone());
			buffer.writeVarInt(payload.rootAxes().size());
			payload.rootAxes().forEach(axis -> LcWireEnums.ROOT_AXIS.write(buffer, axis));
		}
		if (payload.has(POLICY)) {
			writePolicy(buffer, payload.playerPolicy());
		}
		if (payload.has(RETIREMENT)) {
			buffer.writeBoolean(payload.visualRetirement());
			buffer.writeLong(payload.visualRetirementTick());
		}
		if (payload.has(ITEMS)) {
			buffer.writeVarInt(payload.itemTracks().size());
			for (var track : payload.itemTracks()) {
				LcWireEnums.ARM.write(buffer, track.arm());
				ITEM_CODEC.encode(buffer, track.item());
				buffer.writeBoolean(track.sourceId() != null);
				if (track.sourceId() != null) {
					buffer.writeUUID(track.sourceId());
				}
			}
		}
		if (payload.has(OVERRIDES)) {
			writeOverrides(buffer, payload.poseOverrides());
		}
	}

	private static LcAnimationStatePayload decode(RegistryFriendlyByteBuf buffer) {
		var id = buffer.readUUID();
		int fields = buffer.readVarInt();
		long serverTick = buffer.readLong();
		boolean identity = (fields & IDENTITY) != 0;
		boolean clock = (fields & CLOCK) != 0;
		var owner = identity ? buffer.readVarInt() : 0;
		var definition = identity ? Identifier.STREAM_CODEC.decode(buffer) : null;
		var model = identity ? Identifier.STREAM_CODEC.decode(buffer) : null;
		var animationId = identity ? Identifier.STREAM_CODEC.decode(buffer) : null;
		boolean entityTransform = identity && buffer.readBoolean();
		var version = identity ? buffer.readUtf() : "";
		var animation = clock ? buffer.readUtf() : "";
		var time = clock ? buffer.readDouble() : 0;
		var speed = clock ? buffer.readDouble() : 0;
		var paused = clock && buffer.readBoolean();
		var stopped = clock && buffer.readBoolean();
		var revision = clock ? buffer.readLong() : 0;
		var startedTick = clock ? buffer.readLong() : 0;
		var stoppedTick = clock ? buffer.readLong() : 0;
		var termination = clock ? LcWireEnums.TERMINATION.read(buffer) : LcAnimationTermination.UNAVAILABLE;
		Map<String, Double> parameters = new LinkedHashMap<>();
		Set<String> removed = new LinkedHashSet<>();
		if ((fields & PARAMETERS) != 0) {
			var parameterCount = buffer.readVarInt();
			for (int index = 0; index < parameterCount; index++) {
				parameters.put(buffer.readUtf(), buffer.readDouble());
			}
			var removedCount = buffer.readVarInt();
			for (int index = 0; index < removedCount; index++) {
				removed.add(buffer.readUtf());
			}
		}
		var world = (fields & WORLD) != 0 ? readTransform(buffer) : LcTransform.identity();
		boolean root = (fields & ROOT) != 0;
		var rootBone = root ? readNullable(buffer) : null;
		var axes = root ? readRootAxes(buffer) : Set.<LcRootMotion.Axis>of();
		var policy = (fields & POLICY) != 0 ? readPolicy(buffer) : null;
		boolean retirement = (fields & RETIREMENT) != 0;
		var visualRetirement = retirement && buffer.readBoolean();
		var visualRetirementTick = retirement ? buffer.readLong() : 0;
		var tracks = new HashSet<LcHeldItemTrack>();
		if ((fields & ITEMS) != 0) {
			int count = buffer.readVarInt();
			for (int index = 0; index < count; index++) {
				tracks.add(new LcHeldItemTrack(LcWireEnums.ARM.read(buffer), ITEM_CODEC.decode(buffer),
						buffer.readBoolean() ? buffer.readUUID() : null));
			}
		}
		var overrides = (fields & OVERRIDES) != 0 ? readOverrides(buffer) : LcSkeletalPose.empty();
		return new LcAnimationStatePayload(id, fields, owner, definition, model, animationId, entityTransform, version, animation, time, speed, paused,
				stopped, parameters, world, rootBone, axes, policy, serverTick, revision,
				startedTick, stoppedTick, termination, visualRetirement, visualRetirementTick, tracks, overrides, removed);
	}

	private static void writeOverrides(RegistryFriendlyByteBuf buffer, LcSkeletalPose pose) {
		buffer.writeVarInt(pose.bones().size());
		pose.bones().forEach((bone, transform) -> {
			buffer.writeUtf(bone);
			writeTransform(buffer, transform);
			var angles = pose.eulerRotations().get(bone);
			buffer.writeBoolean(angles != null);
			if (angles != null) {
				writeVector(buffer, angles);
			}
		});
	}

	private static LcSkeletalPose readOverrides(RegistryFriendlyByteBuf buffer) {
		var bones = new LinkedHashMap<String, LcTransform>();
		var angles = new LinkedHashMap<String, Vec3>();
		int count = buffer.readVarInt();
		for (int index = 0; index < count; index++) {
			var bone = buffer.readUtf();
			bones.put(bone, readTransform(buffer));
			if (buffer.readBoolean()) {
				angles.put(bone, readVector(buffer));
			}
		}
		return new LcSkeletalPose(bones, angles);
	}

	private static Set<LcRootMotion.Axis> readRootAxes(RegistryFriendlyByteBuf buffer) {
		var values = EnumSet.noneOf(LcRootMotion.Axis.class);
		int count = buffer.readVarInt();
		for (int index = 0; index < count; index++) {
			values.add(LcWireEnums.ROOT_AXIS.read(buffer));
		}
		return values;
	}

	private static void writePolicy(RegistryFriendlyByteBuf buffer, @Nullable LcPlayerAnimationPolicy policy) {
		buffer.writeBoolean(policy != null);
		if (policy == null) {
			return;
		}

		buffer.writeVarInt(policy.sources().size());
		policy.sources().forEach((source, weight) -> {
			Identifier.STREAM_CODEC.encode(buffer, source);
			buffer.writeDouble(weight);
		});
		buffer.writeVarInt(policy.bones().size());
		policy.bones().forEach(buffer::writeUtf);
		buffer.writeVarInt(policy.channels().size());
		policy.channels().forEach(channel -> LcWireEnums.ANIMATION_CHANNEL.write(buffer, channel));
		buffer.writeDouble(policy.weight());
		buffer.writeVarInt(policy.priority());
		Identifier.STREAM_CODEC.encode(buffer, policy.layer());
		LcAnimationTransitionSettings.STREAM_CODEC.encode(buffer, policy.transitions());
		buffer.writeBoolean(policy.firstPersonArms());
	}

	private static @Nullable LcPlayerAnimationPolicy readPolicy(RegistryFriendlyByteBuf buffer) {
		if (!buffer.readBoolean()) {
			return null;
		}

		Map<Identifier, Double> sources = new LinkedHashMap<>();
		var sourceCount = buffer.readVarInt();
		for (int index = 0; index < sourceCount; index++) {
			sources.put(Identifier.STREAM_CODEC.decode(buffer), buffer.readDouble());
		}

		Set<String> bones = new LinkedHashSet<>();
		var boneCount = buffer.readVarInt();
		for (int index = 0; index < boneCount; index++) {
			bones.add(buffer.readUtf());
		}

		Set<Channel> channels = EnumSet.noneOf(Channel.class);
		var channelCount = buffer.readVarInt();
		for (int index = 0; index < channelCount; index++) {
			channels.add(LcWireEnums.ANIMATION_CHANNEL.read(buffer));
		}

		return new LcPlayerAnimationPolicy(sources, bones, channels, buffer.readDouble(), buffer.readVarInt(),
				Identifier.STREAM_CODEC.decode(buffer),
				LcAnimationTransitionSettings.STREAM_CODEC.decode(buffer), buffer.readBoolean());
	}

	private static void writeTransform(RegistryFriendlyByteBuf buffer, LcTransform transform) {
		writeVector(buffer, transform.position());
		var rotation = transform.rotation();
		buffer.writeFloat(rotation.x);
		buffer.writeFloat(rotation.y);
		buffer.writeFloat(rotation.z);
		buffer.writeFloat(rotation.w);
		writeVector(buffer, transform.scale());
	}

	private static LcTransform readTransform(RegistryFriendlyByteBuf buffer) {
		var position = readVector(buffer);
		var rotation = new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
		return new LcTransform(position, rotation, readVector(buffer));
	}

	private static void writeVector(RegistryFriendlyByteBuf buffer, Vec3 value) {
		buffer.writeDouble(value.x);
		buffer.writeDouble(value.y);
		buffer.writeDouble(value.z);
	}

	private static Vec3 readVector(RegistryFriendlyByteBuf buffer) {
		return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	private static void writeNullable(RegistryFriendlyByteBuf buffer, @Nullable String value) {
		buffer.writeBoolean(value != null);
		if (value != null) {
			buffer.writeUtf(value);
		}
	}

	private static @Nullable String readNullable(RegistryFriendlyByteBuf buffer) {
		return buffer.readBoolean() ? buffer.readUtf() : null;
	}

	private boolean has(int field) {
		return (fields & field) != 0;
	}

	public boolean full() {
		return fields == FULL;
	}

	public LcAnimationStatePayload merge(LcAnimationStatePayload previous) {
		if (full()) {
			return this;
		}
		var merged = new LinkedHashMap<>(previous.parameters);
		removedParameters.forEach(merged::remove);
		merged.putAll(parameters);
		boolean clock = has(CLOCK);
		boolean root = has(ROOT);
		boolean retirement = has(RETIREMENT);
		return new LcAnimationStatePayload(instanceId, FULL, previous.ownerEntityId, previous.definitionId,
				previous.modelId, previous.animationId, previous.entityTransform,
				previous.contentVersion, clock ? animationName : previous.animationName,
				clock ? timeSeconds : previous.timeAt(serverTick), clock ? speed : previous.speed,
				clock ? paused : previous.paused, clock ? stopped : previous.stopped, merged,
				has(WORLD) ? worldTransform : previous.worldTransform, root ? rootBone : previous.rootBone,
				root ? rootAxes : previous.rootAxes, has(POLICY) ? playerPolicy : previous.playerPolicy,
				serverTick, clock ? playbackRevision : previous.playbackRevision, clock ? startedTick : previous.startedTick,
				clock ? stoppedTick : previous.stoppedTick, clock ? termination : previous.termination,
				retirement ? visualRetirement : previous.visualRetirement,
				retirement ? visualRetirementTick : previous.visualRetirementTick,
				has(ITEMS) ? itemTracks : previous.itemTracks,
				has(OVERRIDES) ? poseOverrides : previous.poseOverrides, Set.of());
	}

	public LcAnimationSnapshot snapshot(LcAnimationContent content) {
		return snapshot(content, serverTick);
	}

	private double timeAt(long tick) {
		return LcAnimationClock.sampleTime(timeSeconds, serverTick, tick, speed, paused || stopped);
	}

	public LcAnimationSnapshot snapshot(LcAnimationContent content, long tick) {
		return new LcAnimationSnapshot(instanceId, ownerEntityId, Objects.requireNonNull(definitionId), content, animationName,
				timeAt(tick), speed, paused, stopped, LcSkeletalPose.empty(), parameters, worldTransform, rootBone, rootAxes,
				playerPolicy, tick, playbackRevision, startedTick, stoppedTick, termination, poseOverrides,
				visualRetirement, visualRetirementTick, itemTracks, entityTransform);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	@Override
	public void work(IPayloadContext context, Player player) {
		LcClientAnimations.accept(this);
	}
}
