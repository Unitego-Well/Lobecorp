package org.unitego.lobecorp.world.containment.work;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.containment.AbnormalityDefinition;
import org.unitego.lobecorp.registry.world.item.LcItems;
import org.unitego.lobecorp.world.containment.WorkType;
import org.unitego.lobecorp.world.containment.data.SpecimenData;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomSnapshot;
import org.unitego.lobecorp.world.containment.room.ContainmentSight;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public class WorkSession {
	private static final int QUEUE_TICKS = 600;
	private static final int WINDOW_TICKS = 20;
	private static final int RESONANCE_TICKS = 6;
	private static final int REPRESSION_HOLD_TICKS = 6;
	private static final double BONUS_CHANCE = 0.15;
	final UUID id = UUID.randomUUID();
	final UUID worker;
	final UUID supervisor;
	final UUID unit;
	final UUID facility;
	final UUID specimen;
	final GlobalPos core;
	final WorkType type;
	final SpecimenData expected;
	final AbnormalityDefinition definition;
	final long queuedAt;
	final Set<BlockPos> entranceDoors;
	private final WorkerProfile profile;
	private @Nullable WorkClock clock;
	private int positive;
	private int negative;
	private int lastOpportunity = -1;
	private int attempted = -1;
	private int guarded;
	private int holdTicks;
	private List<BlockPos> scanTargets = List.of();
	private ContainmentRoomSnapshot room;
	private BlockPos traceTarget;

	WorkSession(WorkerProfile profile, UUID supervisor, UUID unit, UUID facility, UUID specimen, GlobalPos core, WorkType type,
	            SpecimenData expected, AbnormalityDefinition definition, ContainmentRoomSnapshot room) {
		var entity = profile.workerEntity();
		worker = entity.getUUID();
		this.supervisor = supervisor;
		this.unit = unit;
		this.facility = facility;
		this.specimen = specimen;
		this.core = core;
		this.type = type;
		this.expected = expected;
		this.definition = definition;
		queuedAt = entity.level().getGameTime();
		this.profile = profile;
		entranceDoors = room.boundaryDoors();
		acceptRoom(room);
	}

	boolean queuedExpired(long now) {
		return now - queuedAt >= QUEUE_TICKS;
	}

	boolean active() {
		return clock != null;
	}

	void start(ContainmentRoomSnapshot room) {
		clock = new WorkClock(profile.duration());
		acceptRoom(room);
	}

	void acceptRoom(ContainmentRoomSnapshot room) {
		if (this.room == room) {
			return;
		}

		this.room = room;
		if (type == WorkType.INSIGHT || definition.entityType().isEmpty()) {
			scanTargets = room.interiorPositions().stream()
					.filter(pos -> !room.interiorPositions().contains(pos.below()))
					.sorted(Comparator.comparingLong(BlockPos::asLong)).toList();
			traceTarget = scanTargets.stream().min(Comparator.comparingDouble(pos -> pos.distSqr(core.pos())))
					.orElse(null);
		}
	}

	boolean wasInside(BlockPos position) {
		return room.interiorPositions().contains(position);
	}

	boolean pause() {
		if (clock == null || clock.paused()) {
			return false;
		}
		clock.advance(false);
		holdTicks = 0;
		return true;
	}

	int opportunity() {
		if (clock == null) {
			return -1;
		}

		int count = opportunityCount();
		int before = type == WorkType.ATTACHMENT ? 0 : WINDOW_TICKS;
		int after = type == WorkType.ATTACHMENT ? RESONANCE_TICKS : WINDOW_TICKS;
		for (int index = 0; index < count; index++) {
			if (index > lastOpportunity && clock.inWindow(index, count, before, after)) {
				return index;
			}
		}

		return -1;
	}

	boolean interact(ServerPlayer player, int index, @Nullable LivingEntity target) {
		var clock = this.clock;
		return clock != null && clock.tryInteract(index, opportunity(), opportunityCount(),
				() -> applyInteraction(player, index, target));
	}

	private boolean applyInteraction(ServerPlayer player, int index, @Nullable LivingEntity target) {
		var position = targetPosition(index, target).orElse(null);
		if (position == null) {
			return false;
		}

		var focus = type == WorkType.INSIGHT || target == null ? position.getCenter() : target.getEyePosition();
		double distance = target == null ? player.distanceToSqr(position.getCenter()) : player.distanceToSqr(target);
		boolean valid = switch (type) {
			case INSTINCT -> distance <= 6.25 && aimsAt(player, focus)
					&& (player.getMainHandItem().isEmpty() || player.getMainHandItem().is(ItemTags.MEAT));
			case INSIGHT -> distance >= 4 && distance <= 64
					&& aimsAt(player, focus);
			case ATTACHMENT -> distance >= 4 && distance <= 25 && visible(player, focus)
					&& player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
			case REPRESSION -> holdTicks >= REPRESSION_HOLD_TICKS && pressing(player, focus, distance);
		};
		if (valid) {
			lastOpportunity = index;
			guarded++;
		}

		return valid;
	}

	private int opportunityCount() {
		return definition.boxCount() >= 3 ? 3 : 2;
	}

	private boolean pressing(ServerPlayer player, Vec3 focus, double distance) {
		var held = player.getMainHandItem();
		return (held.is(Items.STICK) || held.is(LcItems.REPRESSION_SUPPRESSOR.get())) && player.isShiftKeyDown()
				&& distance <= 9 && aimsAt(player, focus);
	}

	private static boolean aimsAt(ServerPlayer player, Vec3 target) {
		var origin = player.getEyePosition();
		return player.getViewVector(1).dot(target.subtract(origin).normalize()) >= 0.93 && visible(player, target);
	}

	private static boolean visible(ServerPlayer player, Vec3 target) {
		return ContainmentSight.clip(player.level(), player.getEyePosition(), target, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player).getType() == HitResult.Type.MISS;
	}

	private Optional<BlockPos> targetPosition(int opportunity, @Nullable LivingEntity target) {
		if (opportunity < 0 || opportunity >= opportunityCount()) {
			return Optional.empty();
		}

		if (type != WorkType.INSIGHT || scanTargets.isEmpty()) {
			return Optional.ofNullable(target == null ? traceTarget : target.blockPosition());
		}

		return Optional.of(scanTargets.get(opportunity * scanTargets.size() / opportunityCount()));
	}

	boolean tick(LivingEntity player, @Nullable LivingEntity target) {
		var clock = this.clock;
		if (clock == null) {
			return false;
		}

		clock.advance(true, profile.duration());
		var position = targetPosition(opportunity(), target).orElse(null);
		if (player instanceof ServerPlayer serverPlayer && type == WorkType.REPRESSION && position != null) {
			var focus = target == null ? position.getCenter() : target.getEyePosition();
			double distance = target == null ? player.distanceToSqr(position.getCenter()) : player.distanceToSqr(target);
			holdTicks = pressing(serverPlayer, focus, distance) ? Math.min(holdTicks + 1, REPRESSION_HOLD_TICKS) : 0;
		} else {
			holdTicks = 0;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			cue(serverPlayer, target, clock);
		} else {
			tryEmployeeOpportunity(opportunity(), () ->
					player.getRandom().nextDouble() < profile.chance(type, expected.definition(), definition));
		}
		int total = definition.boxCount();
		int due = clock.boxesDue(total);
		while (positive + negative < due && player.isAlive()) {
			boolean assisted = guarded > 0;
			double chance = profile.chance(type, expected.definition(), definition);
			if (player.getRandom().nextDouble() < chance + (assisted ? BONUS_CHANCE : 0)) {
				positive++;
			} else {
				negative++;
				if (!assisted) {
					WorkRetaliation.apply(player, target, definition.retaliationDamage(), facility);
				}
			}

			if (assisted) {
				guarded--;
			}
		}

		return positive + negative == total;
	}

	boolean tryEmployeeOpportunity(int index, BooleanSupplier check) {
		if (index < 0 || index <= attempted) {
			return false;
		}
		attempted = index;
		if (check.getAsBoolean()) {
			guarded++;
			return true;
		}
		return false;
	}

	private void cue(ServerPlayer player, @Nullable LivingEntity target, WorkClock clock) {
		int index = opportunity();
		var position = targetPosition(index, target).orElse(null);
		if (position == null) {
			return;
		}

		int center = clock.center(index, opportunityCount());
		int cueTime = type == WorkType.ATTACHMENT ? center : center - WINDOW_TICKS;
		if (clock.elapsed() != cueTime) {
			return;
		}

		var focus = type == WorkType.INSIGHT || target == null ? position.getCenter() : target.getEyePosition();
		var particle = switch (type) {
			case INSTINCT -> ParticleTypes.CRIT;
			case INSIGHT -> ParticleTypes.END_ROD;
			case ATTACHMENT -> ParticleTypes.NOTE;
			case REPRESSION -> ParticleTypes.ELECTRIC_SPARK;
		};

		player.level().sendParticles(particle, focus.x, focus.y, focus.z, 8, 0.2, 0.2, 0.2, 0.02);
		if (type == WorkType.ATTACHMENT) {
			player.level().playSound(null, position, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7F, 1F);
		}
	}

	int positive() {
		return positive;
	}

	int counterDelta() {
		return negative > positive ? -1 : 0;
	}

	void grow() {
		profile.grow(type, definition.dangerLevel(), positive, positive + negative, definition.boxCount());
	}

	WorkSnapshot snapshot(WorkSnapshot.Phase phase, @Nullable LivingEntity target) {
		var clock = this.clock;
		int index = phase == WorkSnapshot.Phase.ACTIVE ? opportunity() : -1;
		return new WorkSnapshot(id, unit, type, phase, positive, negative, definition.boxCount(), index,
				targetPosition(index, target), clock == null ? 0 : clock.elapsed(), clock == null ? 0 : clock.duration(),
				phase == WorkSnapshot.Phase.ACTIVE && clock != null && clock.paused());
	}
}
