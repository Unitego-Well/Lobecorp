package org.unitego.lobecorp.world.containment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.Optional;
import java.util.UUID;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public final class SpecimenBehaviorState {
	public static final Codec<SpecimenBehaviorState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.optionalFieldOf("holder").forGetter(SpecimenBehaviorState::holder),
			NON_NEGATIVE_LONG.optionalFieldOf("version", 0L).forGetter(SpecimenBehaviorState::version),
			NON_NEGATIVE_LONG.optionalFieldOf("started", 0L).forGetter(SpecimenBehaviorState::started)
	).apply(instance, SpecimenBehaviorState::new));

	private final Optional<UUID> holder;
	private final long version;
	private final long started;

	public SpecimenBehaviorState(Optional<UUID> holder, long version, long started) {
		this.holder = holder;
		this.version = version;
		this.started = started;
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

	public SpecimenBehaviorState clearHolder() {
		return new SpecimenBehaviorState(Optional.empty(), version, 0);
	}
}
