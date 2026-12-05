package org.unitego.lobecorp.world.containment.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.world.containment.SpecimenBehaviorState;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public class SpecimenData {
	private static final Codec<Double> STABILITY_CODEC = Codec.doubleRange(0, 1).validate(value ->
			Double.isFinite(value) ? DataResult.success(value) : DataResult.error(() -> "Stability must be finite"));
	public static final Codec<SpecimenData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ResourceKey.codec(LcRegistrieKeys.ABNORMALITY).fieldOf("definition").forGetter(SpecimenData::definition),
			SpecimenState.CODEC.fieldOf("state").forGetter(SpecimenData::state),
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("qliphoth").forGetter(SpecimenData::qliphoth),
			STABILITY_CODEC.fieldOf("stability").forGetter(SpecimenData::stability),
			GlobalPos.CODEC.optionalFieldOf("unit").forGetter(SpecimenData::unit),
			UUIDUtil.CODEC.optionalFieldOf("entity").forGetter(SpecimenData::entity),
			GlobalPos.CODEC.optionalFieldOf("last_position").forGetter(SpecimenData::lastPosition),
			NON_NEGATIVE_LONG.optionalFieldOf("revive_expire_game_time", 0L).forGetter(SpecimenData::reviveExpireGameTime),
			NON_NEGATIVE_LONG.optionalFieldOf("migration_expire_game_time", 0L).forGetter(SpecimenData::migrationExpireGameTime),
			NON_NEGATIVE_LONG.optionalFieldOf("wild_shell_expire_game_time", 0L).forGetter(SpecimenData::wildShellExpireGameTime),
			NON_NEGATIVE_LONG.fieldOf("claim_version").forGetter(SpecimenData::claimVersion),
			UUIDUtil.CODEC.optionalFieldOf("unit_id").forGetter(SpecimenData::unitId),
			Codec.BOOL.optionalFieldOf("pending_shell_spawn", false).forGetter(SpecimenData::pendingShellSpawn),
			Codec.BOOL.optionalFieldOf("pending_recovery_drop", false).forGetter(SpecimenData::pendingRecoveryDrop),
			NON_NEGATIVE_LONG.optionalFieldOf("meltdown_expire_game_time", 0L).forGetter(SpecimenData::meltdownExpireGameTime),
			SpecimenBehaviorState.CODEC.optionalFieldOf("behavior").forGetter(data -> Optional.of(data.behavior()))
	).apply(instance, SpecimenData::new));

	private final ResourceKey<AbnormalityDefinition> definition;
	private final SpecimenState state;
	private final int qliphoth;
	private final double stability;
	private final Optional<GlobalPos> unit;
	private final Optional<UUID> entity;
	private final Optional<GlobalPos> lastPosition;
	private final long reviveExpireGameTime;
	private final long migrationExpireGameTime;
	private final long wildShellExpireGameTime;
	private final long claimVersion;
	private final Optional<UUID> unitId;
	private final boolean pendingShellSpawn;
	private final boolean pendingRecoveryDrop;
	private final long meltdownExpireGameTime;
	private final SpecimenBehaviorState behavior;

	public SpecimenData(ResourceKey<AbnormalityDefinition> definition, SpecimenState state, int qliphoth,
	                    double stability, Optional<GlobalPos> unit, Optional<UUID> entity,
	                    Optional<GlobalPos> lastPosition, long reviveExpireGameTime, long migrationExpireGameTime,
	                    long wildShellExpireGameTime, long claimVersion) {
		this(definition, state, qliphoth, stability, unit, entity, lastPosition, reviveExpireGameTime,
				migrationExpireGameTime, wildShellExpireGameTime, claimVersion, Optional.empty(), false, false, 0, Optional.empty());
	}

	private SpecimenData(ResourceKey<AbnormalityDefinition> definition, SpecimenState state, int qliphoth,
	                     double stability, Optional<GlobalPos> unit, Optional<UUID> entity,
	                     Optional<GlobalPos> lastPosition, long reviveExpireGameTime, long migrationExpireGameTime,
	                     long wildShellExpireGameTime, long claimVersion, Optional<UUID> unitId, boolean pendingShellSpawn,
	                     boolean pendingRecoveryDrop, long meltdownExpireGameTime, Optional<SpecimenBehaviorState> behavior) {
		if (qliphoth < 0 || !Double.isFinite(stability) || stability < 0 || stability > 1
				|| reviveExpireGameTime < 0 || migrationExpireGameTime < 0 || wildShellExpireGameTime < 0 || claimVersion < 0) {
			throw new IllegalArgumentException("Invalid specimen state values");
		}

		this.definition = Objects.requireNonNull(definition);
		this.state = Objects.requireNonNull(state);
		this.qliphoth = qliphoth;
		this.stability = stability;
		this.unit = Objects.requireNonNull(unit);
		this.entity = Objects.requireNonNull(entity);
		this.lastPosition = Objects.requireNonNull(lastPosition);
		this.reviveExpireGameTime = reviveExpireGameTime;
		this.migrationExpireGameTime = migrationExpireGameTime;
		this.wildShellExpireGameTime = wildShellExpireGameTime;
		this.claimVersion = claimVersion;
		this.unitId = unitId;
		this.pendingShellSpawn = pendingShellSpawn;
		this.pendingRecoveryDrop = pendingRecoveryDrop;
		this.meltdownExpireGameTime = meltdownExpireGameTime;
		this.behavior = behavior.orElseGet(SpecimenBehaviorState::empty);
	}

	public ResourceKey<AbnormalityDefinition> definition() {
		return definition;
	}

	public SpecimenState state() {
		return state;
	}

	public int qliphoth() {
		return qliphoth;
	}

	public double stability() {
		return stability;
	}

	public Optional<GlobalPos> unit() {
		return unit;
	}

	public Optional<UUID> entity() {
		return entity;
	}

	public Optional<GlobalPos> lastPosition() {
		return lastPosition;
	}

	SpecimenData withLastPosition(GlobalPos position) {
		return new SpecimenData(definition, state, qliphoth, stability, unit, entity, Optional.of(position),
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, claimVersion, unitId,
				pendingShellSpawn, pendingRecoveryDrop, meltdownExpireGameTime, Optional.of(behavior));
	}

	public long reviveExpireGameTime() {
		return reviveExpireGameTime;
	}

	public long migrationExpireGameTime() {
		return migrationExpireGameTime;
	}

	public long wildShellExpireGameTime() {
		return wildShellExpireGameTime;
	}

	public long claimVersion() {
		return claimVersion;
	}

	public Optional<UUID> unitId() {
		return unitId;
	}

	public boolean pendingShellSpawn() {
		return pendingShellSpawn;
	}

	public boolean pendingRecoveryDrop() {
		return pendingRecoveryDrop;
	}

	public SpecimenBehaviorState behavior() {
		return behavior;
	}

	public SpecimenData withBehavior(SpecimenBehaviorState nextBehavior) {
		return new SpecimenData(definition, state, qliphoth, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, claimVersion, unitId,
				pendingShellSpawn, pendingRecoveryDrop, meltdownExpireGameTime, Optional.of(nextBehavior));
	}

	public SpecimenData withClaimVersion(long version) {
		return new SpecimenData(definition, state, qliphoth, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, version, unitId,
				pendingShellSpawn, pendingRecoveryDrop, meltdownExpireGameTime, Optional.of(behavior));
	}

	public SpecimenData withWorkResult(int counter, long version) {
		return new SpecimenData(definition, state, counter, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, version, unitId,
				pendingShellSpawn, pendingRecoveryDrop, meltdownExpireGameTime, Optional.of(behavior));
	}

	SpecimenData withConvertedDefinition(ResourceKey<AbnormalityDefinition> species, int counter) {
		return new SpecimenData(species, state, counter, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, claimVersion, unitId,
				pendingShellSpawn, pendingRecoveryDrop, 0, Optional.of(behavior));
	}

	public SpecimenData withState(SpecimenState nextState, Optional<GlobalPos> nextUnit, Optional<UUID> nextEntity,
	                              Optional<GlobalPos> position, long reviveDeadline, long migrationDeadline,
	                              long shellDeadline, double nextStability) {
		return new SpecimenData(definition, nextState, qliphoth, nextStability, nextUnit, nextEntity, position,
				reviveDeadline, migrationDeadline, shellDeadline, claimVersion,
				nextUnit.isPresent() ? unitId : Optional.empty(), false, false, 0, Optional.of(behavior));
	}

	public SpecimenData withUnitId(UUID nextUnitId) {
		return new SpecimenData(definition, state, qliphoth, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, claimVersion,
				Optional.of(nextUnitId), pendingShellSpawn, pendingRecoveryDrop, meltdownExpireGameTime, Optional.of(behavior));
	}

	public SpecimenData pendingShellAt(GlobalPos position, long deadline) {
		return new SpecimenData(definition, SpecimenState.WILD_EGG_SHELL, qliphoth, stability, unit,
				Optional.empty(), Optional.of(position), 0, migrationExpireGameTime, deadline, claimVersion, unitId, true, false, 0, Optional.of(behavior));
	}

	public SpecimenData withRecoveryDrop(boolean pending) {
		return new SpecimenData(definition, state, qliphoth, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, claimVersion, unitId,
				pendingShellSpawn, pending, meltdownExpireGameTime, Optional.of(behavior));
	}

	public long meltdownExpireGameTime() {
		return meltdownExpireGameTime;
	}

	public SpecimenData withMeltdown(long deadline) {
		return new SpecimenData(definition, state, qliphoth, stability, unit, entity, lastPosition,
				reviveExpireGameTime, migrationExpireGameTime, wildShellExpireGameTime, claimVersion, unitId,
				pendingShellSpawn, pendingRecoveryDrop, deadline, Optional.of(behavior));
	}
}
