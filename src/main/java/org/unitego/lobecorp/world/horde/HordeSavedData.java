package org.unitego.lobecorp.world.horde;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.entity.combat.CombatData.Affiliation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/// 只持久化事件、线路和正常参战关系，不保存逐个虚拟单位。
public class HordeSavedData extends SavedData {
	public static final Codec<HordeSavedData> CODEC = CompoundTag.CODEC.xmap(HordeSavedData::load, HordeSavedData::save);
	private static final SavedDataType<HordeSavedData> TYPE =
			new SavedDataType<>(Lobecorp.id("horde_events_gpu_v1"), HordeSavedData::new, CODEC);
	private final Map<UUID, HordeInstance> events = new LinkedHashMap<>();
	private final Map<String, HordeTargetAssignment> targets = new LinkedHashMap<>();
	private final Map<UUID, UUID> memberEvents = new LinkedHashMap<>();
	private long clock;

	public static HordeSavedData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	private static HordeSavedData load(CompoundTag tag) {
		var data = new HordeSavedData();
		data.clock = Math.max(0, tag.getLongOr("clock", 0));
		for (var element : tag.getListOrEmpty("events")) {
			if (element instanceof CompoundTag eventTag) {
				try {
					var event = HordeInstance.load(eventTag);
					data.events.put(event.id(), event);
				} catch (IllegalArgumentException exception) {
					Lobecorp.LOGGER.warn("Failed to restore horde event record", exception);
				}
			}
		}
		for (var element : tag.getListOrEmpty("memberships")) {
			if (element instanceof CompoundTag member) {
				try {
					data.memberEvents.put(UUID.fromString(member.getStringOr("member", "")),
							UUID.fromString(member.getStringOr("event", "")));
				} catch (IllegalArgumentException exception) {
					Lobecorp.LOGGER.warn("Failed to restore horde membership", exception);
				}
			}
		}
		for (var element : tag.getListOrEmpty("targets")) {
			if (element instanceof CompoundTag targetTag) {
				try {
					var target = HordeTargetAssignment.load(targetTag);
					data.targets.put(target.key, target);
				} catch (IllegalArgumentException exception) {
					Lobecorp.LOGGER.warn("Failed to restore horde participation record", exception);
				}
			}
		}
		return data;

	}

	public Map<UUID, UUID> memberEvents() {
		return memberEvents;
	}

	public Map<UUID, HordeInstance> events() {
		return events;
	}

	public Map<String, HordeTargetAssignment> targets() {
		return targets;
	}

	public @Nullable HordeTargetAssignment findTarget(HordeInstance event, IHordeProfile profile, String targetId) {
		String domain = HordeTargetAssignment.domainKey(event.dimension(), profile);
		var target = targets.get(domain + "|" + targetId);
		return target != null && target.dimension.equals(event.dimension()) && target.domain.equals(domain)
				&& target.target.toString().equals(targetId) ? target : null;
	}

	public long occupied(UUID target) {
		return targets.values().stream().filter(allocation -> allocation.target.equals(target))
				.mapToLong(HordeTargetAssignment::occupied).sum();
	}

	public boolean hasMemberEvidence(HordeInstance event, IHordeProfile profile, HordeTargetAssignment target,
	                                 UUID member, @Nullable Affiliation affiliation) {
		if (events.get(event.id()) != event || !event.running() || !event.profile().equals(profile.id())
				|| findTarget(event, profile, target.target.toString()) != target) {
			return false;
		}

		var owner = memberEvents.get(member);
		if (owner != null && !owner.equals(event.id()) || affiliation != null
				&& (!affiliation.faction().equals(profile.faction()) || !affiliation.group().equals(event.id().toString()))) {
			return false;
		}

		return (owner != null || target.members.contains(member) || affiliation != null)
				&& targets.values().stream().noneMatch(other -> other != target && other.members.contains(member));
	}

	public boolean restoreMember(HordeInstance event, IHordeProfile profile, HordeTargetAssignment target, UUID member,
	                             @Nullable Affiliation affiliation, float maximumHealth) {
		if (!hasMemberEvidence(event, profile, target, member, affiliation) || !hasRoomForMember(target, member, maximumHealth)) {
			return false;
		}

		boolean added = target.members.add(member);
		UUID previous = memberEvents.put(member, event.id());
		if (added || previous == null) {
			setDirty();
		}

		return true;
	}

	public boolean hasRoomForMember(HordeTargetAssignment target, UUID member, float maximumHealth) {
		int needed = target.members.contains(member) ? 0 : 1;
		return target.retryUntil <= clock && (long) target.occupied() + needed <= Math.min(target.quota, target.maximumQuota)
				&& occupied(target.target) + needed <= HordeRules.maximumQuota(maximumHealth);
	}

	public long clock() {
		return clock;
	}

	public void advance() {
		clock++;
		setDirty();
	}

	private CompoundTag save() {
		var tag = new CompoundTag();
		tag.putLong("clock", clock);
		var eventTags = new ListTag();
		events.values().forEach(event -> eventTags.add(event.save()));
		tag.put("events", eventTags);
		var targetTags = new ListTag();
		targets.values().forEach(target -> targetTags.add(target.save()));
		tag.put("targets", targetTags);
		var memberships = new ListTag();
		memberEvents.forEach((member, event) -> {
			var membership = new CompoundTag();
			membership.putString("member", member.toString());
			membership.putString("event", event.toString());
			memberships.add(membership);
		});
		tag.put("memberships", memberships);
		return tag;
	}
}
