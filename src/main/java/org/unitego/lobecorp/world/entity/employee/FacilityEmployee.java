package org.unitego.lobecorp.world.entity.employee;

import org.unitego.egoequipment.api.SuitSlot;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.containment.work.WorkerProfile;
import org.unitego.lobecorp.world.entity.employee.EmployeeAi.Route;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.util.UUID;

public final class FacilityEmployee extends PathfinderMob implements WorkerProfile {
	private @Nullable UUID facility;
	private @Nullable UUID supervisor;
	private @Nullable Route route;
	private int crossed;
	private boolean exiting;

	public FacilityEmployee(EntityType<? extends FacilityEmployee> type, Level level) {
		super(type, level);
	}

	public void hire(UUID facility, UUID supervisor) {
		this.facility = facility;
		this.supervisor = supervisor;
		setPersistenceRequired();
	}

	public boolean serves(UUID facility, UUID supervisor) {
		return facility.equals(this.facility) && supervisor.equals(this.supervisor);
	}

	@Override
	public FacilityEmployee workerEntity() {
		return this;
	}

	public boolean assign(Route next) {
		if (route != null || !isAlive()) {
			return false;
		}
		route = next;
		crossed = 0;
		exiting = false;
		return true;
	}

	public boolean available() {
		return isAlive() && route == null;
	}

	public void beginExit() {
		if (route != null && !exiting) {
			crossed = route.exitIndex(position(), crossed);
			exiting = true;
		}
	}

	public boolean readyToWork() {
		return route != null && !exiting && crossed == route.gates().size()
				&& distanceToSqr(route.work().getCenter()) <= 2;
	}

	public boolean mayUseDoor(UUID unit, BlockPos door) {
		return route != null && route.unit().equals(unit) && mayUseDoor(door);
	}

	public boolean mayUseDoor(BlockPos door) {
		return route != null && route.dimension().equals(level().dimension()) && route.permits(door, crossed, exiting);
	}

	public @Nullable BlockPos pairedDoor(BlockPos door) {
		return route == null ? null : route.partner(door);
	}

	public boolean exiting() {
		return exiting;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!(player instanceof ServerPlayer serverPlayer) || !serverPlayer.getUUID().equals(supervisor)
				|| !isAlive() || !serverPlayer.isShiftKeyDown()) {
			return super.mobInteract(player, hand);
		}
		var handler = CuriosApi.getCuriosInventory(this)
				.flatMap(inventory -> inventory.getStacksHandler(EgoCurioSlots.SUIT_IDENTIFIER)).orElse(null);
		if (handler == null || handler.getStacks().getSlots() == 0) {
			return InteractionResult.PASS;
		}
		var slot = handler.getStacks();
		var held = player.getItemInHand(hand);
		var equipped = slot.getStackInSlot(0);
		if (held.isEmpty()) {
			if (equipped.isEmpty()) {
				return InteractionResult.PASS;
			}
			slot.setStackInSlot(0, ItemStack.EMPTY);
			player.setItemInHand(hand, equipped);
			return InteractionResult.SUCCESS;
		}
		var context = new SlotContext(EgoCurioSlots.SUIT_IDENTIFIER, this, 0, false, true);
		if (EgoArmorItems.suit(held) == null || !equipped.isEmpty() || !SuitSlot.canEquip(context, held)) {
			return InteractionResult.PASS;
		}
		slot.setStackInSlot(0, held.copyWithCount(1));
		if (!player.isCreative()) {
			held.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}

	@Nullable Route route() { return route; }
	int crossed() { return crossed; }

	void crossedGate() {
		crossed += exiting ? -1 : 1;
	}

	void finishExit() {
		route = null;
		crossed = 0;
		exiting = false;
	}

	@Override
	protected Brain<FacilityEmployee> makeBrain(Brain.Packed packed) {
		return EmployeeAi.makeBrain(this, packed);
	}

	@Override
	@SuppressWarnings("unchecked")
	public Brain<FacilityEmployee> getBrain() {
		return (Brain<FacilityEmployee>) super.getBrain();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		EmployeeAi.tick(level, this);
		getBrain().tick(level, this);
		super.customServerAiStep(level);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("facility", UUIDUtil.CODEC, facility);
		output.storeNullable("supervisor", UUIDUtil.CODEC, supervisor);
		output.storeNullable("employee_route", EmployeeAi.Route.CODEC, route);
		output.putInt("employee_crossed", crossed);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		facility = input.read("facility", UUIDUtil.CODEC).orElse(null);
		supervisor = input.read("supervisor", UUIDUtil.CODEC).orElse(null);
		route = input.read("employee_route", EmployeeAi.Route.CODEC).orElse(null);
		crossed = route == null ? 0 : Math.clamp(input.getIntOr("employee_crossed", 0), 0, route.gates().size());
		exiting = false;
		beginExit();
	}
}
