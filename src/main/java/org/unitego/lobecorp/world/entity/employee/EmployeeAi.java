package org.unitego.lobecorp.world.entity.employee;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.util.entity.ai.BrainUtil;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.room.IContainmentDoorBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentRoomSnapshot;
import org.unitego.lobecorp.world.containment.work.WorkSessions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class EmployeeAi {
	private static final Brain.Provider<FacilityEmployee> BRAIN = BrainUtil.provider(EmployeeAi::activities)
			.addMemoryTypes(MemoryModuleType.WALK_TARGET, MemoryModuleType.PATH, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
			.build();

	private EmployeeAi() {}

	private static List<ActivityData<FacilityEmployee>> activities(FacilityEmployee employee) {
		return List.of(ActivityData.create(Activity.IDLE, 0, ImmutableList.of(new MoveToTargetSink())));
	}

	static Brain<FacilityEmployee> makeBrain(FacilityEmployee employee, Brain.Packed packed) {
		var brain = BRAIN.makeBrain(employee, packed);
		brain.setActiveActivityToFirstValid(ImmutableList.of(Activity.IDLE));
		return brain;
	}

	public static Optional<Route> plan(ServerLevel level, FacilitySavedData ledger, UUID unit, BlockPos core,
	                                   ContainmentRoomSnapshot room, FacilityEmployee employee) {
		for (var position : room.boundaryDoors().stream()
				.sorted(Comparator.comparingDouble(door -> employee.distanceToSqr(door.getCenter()))).toList()) {
			var state = level.getBlockState(position);
			if (!(state.getBlock() instanceof IContainmentDoorBlock door)) {
				continue;
			}
			var inner = door.resolveControllerPos(level, position, state);
			if (!level.isLoaded(inner) || !ledger.ownsDoor(unit, GlobalPos.of(level.dimension(), inner))) {
				continue;
			}
			var outside = door.outsideFacing(level, position, state);
			var workSide = inner.relative(outside.getOpposite());
			if (!room.interiorPositions().contains(workSide) && room.interiorPositions().contains(inner.relative(outside))) {
				workSide = inner.relative(outside);
				outside = outside.getOpposite();
			}
			if (!room.interiorPositions().contains(workSide)) {
				continue;
			}
			var gates = new ArrayList<Gate>();
			var partner = ledger.airlockPartner(GlobalPos.of(level.dimension(), inner)).orElse(null);
			if (partner != null) {
				if (!partner.dimension().equals(level.dimension()) || !level.isLoaded(partner.pos()) || !ledger.ownsDoor(unit, partner)) {
					continue;
				}
				var outerState = level.getBlockState(partner.pos());
				if (!(outerState.getBlock() instanceof IContainmentDoorBlock outerDoor)) {
					continue;
				}
				var outerSide = outerDoor.outsideFacing(level, partner.pos(), outerState);
				if (partner.pos().relative(outerSide).distSqr(inner) < partner.pos().relative(outerSide.getOpposite()).distSqr(inner)) {
					outerSide = outerSide.getOpposite();
				}
				gates.add(new Gate(partner.pos(), partner.pos().relative(outerSide), partner.pos().relative(outerSide.getOpposite())));
			}
			gates.add(new Gate(inner, inner.relative(outside), workSide));
			var insideEntrance = workSide;
			var work = room.interiorPositions().stream().filter(pos -> !room.interiorPositions().contains(pos.below()))
					.filter(pos -> !pos.equals(insideEntrance))
					.min(Comparator.comparingDouble(pos -> pos.distSqr(core))).orElse(insideEntrance);
			return Optional.of(new Route(unit, GlobalPos.of(level.dimension(), work), gates));
		}
		return Optional.empty();
	}

	static void tick(ServerLevel level, FacilityEmployee employee) {
		var route = employee.route();
		if (route == null) {
			return;
		}
		if (!route.dimension().equals(level.dimension())) {
			employee.finishExit();
			stop(employee);
			return;
		}
		if (!employee.exiting() && !WorkSessions.assigned(level.getServer(), employee, route.unit())) {
			employee.beginExit();
		}

		int index = employee.exiting() ? employee.crossed() - 1 : employee.crossed();
		if (index < 0) {
			employee.finishExit();
			stop(employee);
			return;
		}
		if (index >= route.gates().size()) {
			if (!employee.readyToWork()) {
				move(employee, route.work());
			} else {
				stop(employee);
			}
			return;
		}
		var gate = route.gates().get(index);
		var from = employee.exiting() ? gate.into : gate.from;
		var destination = employee.exiting() ? gate.from : gate.into;
		if (Gate.reachedSide(employee.position(), gate.door, destination)) {
			if (level.isLoaded(gate.door)) {
				var crossedState = level.getBlockState(gate.door);
				if (crossedState.getBlock() instanceof IContainmentDoorBlock crossedDoor) {
					crossedDoor.finishEmployeePass(level, gate.door, crossedState);
				}
			}
			employee.crossedGate();
			return;
		}
		if (!level.isLoaded(gate.door)) {
			stop(employee);
			return;
		}
		var state = level.getBlockState(gate.door);
		if (!(state.getBlock() instanceof IContainmentDoorBlock door) || door.isOpen(level, gate.door, state)) {
			move(employee, destination);
		} else if (employee.distanceToSqr(gate.door.getCenter()) > 5) {
			move(employee, from);
		} else if (door.tryEmployeePass(level, gate.door, state, employee)) {
			move(employee, destination);
		} else {
			stop(employee);
		}
	}

	private static void move(FacilityEmployee employee, BlockPos target) {
		var brain = employee.getBrain();
		if (brain.getMemory(MemoryModuleType.WALK_TARGET)
				.filter(current -> current.getTarget().currentBlockPosition().equals(target)).isEmpty()) {
			brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 0.9F, 0));
		}
	}

	private static void stop(FacilityEmployee employee) {
		employee.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		employee.getNavigation().stop();
	}

	public static final class Route {
		public static final Codec<Route> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("unit").forGetter(Route::unit),
				GlobalPos.CODEC.fieldOf("work").forGetter(route -> route.work),
				Gate.CODEC.listOf(1, 2).fieldOf("gates").forGetter(Route::gates)
		).apply(instance, Route::new));

		private final UUID unit;
		private final GlobalPos work;
		private final List<Gate> gates;

		public Route(UUID unit, GlobalPos work, List<Gate> gates) {
			this.unit = unit;
			this.work = work;
			this.gates = List.copyOf(gates);
		}

		public UUID unit() { return unit; }
		public ResourceKey<Level> dimension() { return work.dimension(); }
		public BlockPos work() { return work.pos(); }
		public List<Gate> gates() { return gates; }

		public boolean permits(BlockPos door, int crossed, boolean exiting) {
			int index = exiting ? crossed - 1 : crossed;
			return index >= 0 && index < gates.size() && gates.get(index).door.equals(door);
		}

		public @Nullable BlockPos partner(BlockPos door) {
			if (gates.size() != 2) {
				return null;
			}
			if (gates.getFirst().door.equals(door)) {
				return gates.getLast().door;
			}
			return gates.getLast().door.equals(door) ? gates.getFirst().door : null;
		}

		public int exitIndex(Vec3 position, int crossed) {
			if (crossed < gates.size()) {
				var next = gates.get(crossed);
				if (Gate.reachedSide(position, next.door, next.into) || BlockPos.containing(position).equals(next.door)) {
					return crossed + 1;
				}
			}
			return crossed;
		}
	}

	public static final class Gate {
		private static final Codec<Gate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				BlockPos.CODEC.fieldOf("door").forGetter(gate -> gate.door),
				BlockPos.CODEC.fieldOf("from").forGetter(gate -> gate.from),
				BlockPos.CODEC.fieldOf("into").forGetter(gate -> gate.into)
		).apply(instance, Gate::new));

		private final BlockPos door;
		private final BlockPos from;
		private final BlockPos into;

		public Gate(BlockPos door, BlockPos from, BlockPos into) {
			this.door = door;
			this.from = from;
			this.into = into;
		}

		private static boolean reachedSide(Vec3 position, BlockPos door, BlockPos side) {
			var normal = Vec3.atLowerCornerOf(side.subtract(door));
			var offset = position.subtract(door.getCenter());
			double forward = offset.dot(normal);
			return forward >= 0.8 && forward <= 2.5 && offset.subtract(normal.scale(forward)).lengthSqr() <= 2.25;
		}
	}
}
