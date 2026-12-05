package org.unitego.lobecorp.world.containment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.Optional;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public final class SpecimenBehaviorState {
	private static final Codec<Set<UUID>> BLESSINGS = UUIDUtil.CODEC.listOf(0, FacilitySpecialEvents.BLESSING_LIMIT)
			.validate(ids -> new LinkedHashSet<>(ids).size() == ids.size()
					? DataResult.success(ids) : DataResult.error(() -> "Duplicate blessed worker"))
			.xmap(Set::copyOf, ids -> ids.stream().sorted().toList());
	public static final Codec<SpecimenBehaviorState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.optionalFieldOf("holder").forGetter(SpecimenBehaviorState::holder),
			NON_NEGATIVE_LONG.optionalFieldOf("version", 0L).forGetter(SpecimenBehaviorState::version),
			NON_NEGATIVE_LONG.optionalFieldOf("started", 0L).forGetter(SpecimenBehaviorState::started),
			Codec.intRange(0, 3).optionalFieldOf("charge", 0).forGetter(SpecimenBehaviorState::charge),
			NON_NEGATIVE_LONG.optionalFieldOf("cooldown_until", 0L).forGetter(SpecimenBehaviorState::cooldownUntil),
			NON_NEGATIVE_LONG.optionalFieldOf("swan_cooldown_until", 0L).forGetter(SpecimenBehaviorState::swanCooldownUntil),
			BLESSINGS.optionalFieldOf("blessed_workers", Set.of()).forGetter(SpecimenBehaviorState::blessedWorkers)
	).apply(instance, SpecimenBehaviorState::new));

	private final Optional<UUID> holder;
	private final long version;
	private final long started;
	private final int charge;
	private final long cooldownUntil;
	private final long swanCooldownUntil;
	private final Set<UUID> blessedWorkers;

	public SpecimenBehaviorState(Optional<UUID> holder, long version, long started) {
		this(holder, version, started, 0, 0);
	}

	public SpecimenBehaviorState(Optional<UUID> holder, long version, long started, int charge, long cooldownUntil) {
		this(holder, version, started, charge, cooldownUntil, 0, Set.of());
	}

	private SpecimenBehaviorState(Optional<UUID> holder, long version, long started, int charge, long cooldownUntil,
	                              long swanCooldownUntil, Set<UUID> blessedWorkers) {
		this.holder = holder;
		this.version = version;
		this.started = started;
		this.charge = charge;
		this.cooldownUntil = cooldownUntil;
		this.swanCooldownUntil = swanCooldownUntil;
		this.blessedWorkers = Set.copyOf(blessedWorkers);
	}

	public static SpecimenBehaviorState empty() {
		return new SpecimenBehaviorState(Optional.empty(), 0, 0);
	}

	public Optional<UUID> holder() {
		return holder;
	}

	public long version() {
		return version;
	}

	public long started() {
		return started;
	}

	public int charge() {
		return charge;
	}

	public long cooldownUntil() {
		return cooldownUntil;
	}

	public SpecimenBehaviorState clearHolder() {
		return new SpecimenBehaviorState(Optional.empty(), version, 0, charge, cooldownUntil, swanCooldownUntil, blessedWorkers);
	}

	public long swanCooldownUntil() {
		return swanCooldownUntil;
	}

	public Set<UUID> blessedWorkers() {
		return blessedWorkers;
	}

	public SpecimenBehaviorState withSwanCooldown(long deadline) {
		return new SpecimenBehaviorState(holder, version, started, charge, cooldownUntil, deadline, blessedWorkers);
	}

	public SpecimenBehaviorState bless(UUID worker) {
		if (blessedWorkers.contains(worker) || blessedWorkers.size() >= FacilitySpecialEvents.BLESSING_LIMIT) {
			return this;
		}
		var next = new LinkedHashSet<>(blessedWorkers);
		next.add(worker);
		return new SpecimenBehaviorState(holder, version, started, charge, cooldownUntil, swanCooldownUntil, next);
	}
}
