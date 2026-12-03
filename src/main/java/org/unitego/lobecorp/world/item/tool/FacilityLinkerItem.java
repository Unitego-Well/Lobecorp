package org.unitego.lobecorp.world.item.tool;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.room.IContainmentDoorBlock;
import org.unitego.lobecorp.world.containment.room.CustomDoorNodeBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentAlarmLampBlock;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;
import org.unitego.lobecorp.world.containment.room.FacilityStationBlock;
import org.unitego.lobecorp.world.containment.room.FacilityStationBlockEntity;
import org.unitego.lobecorp.world.containment.room.FacilityStations;
import org.unitego.lobecorp.world.item.component.FacilityLinkerData;

public class FacilityLinkerItem extends Item {
	private static final double STATION_LINK_DISTANCE_SQUARED = 32 * 32;
	public FacilityLinkerItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
		var position = context.getClickedPos();
		var state = context.getLevel().getBlockState(position);
		boolean coreTarget = state.getBlock() instanceof ContainmentCoreBlock;
		if (!coreTarget && !(state.getBlock() instanceof IContainmentDoorBlock || state.getBlock() instanceof FacilityStationBlock
				|| state.getBlock() instanceof ContainmentAlarmLampBlock)) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		var component = LcDataComponents.FACILITY_LINKER.get();
		var data = stack.get(component);
		if (state.getBlock() instanceof IContainmentDoorBlock door && (player.isShiftKeyDown() || data != null && data.door())) {
			var controller = door.resolveControllerPos(level, position, state);
			if (!level.isLoaded(controller)) {
				return feedback(player, ContainmentTranslationKeys.AIRLOCK_DENIED, false);
			}
			return linkAirlock(stack, player, level, controller, data);
		}
		var source = data != null && !data.door() && data.core().dimension().equals(level.dimension()) && level.isLoaded(data.core().pos())
				&& level.getBlockEntity(data.core().pos()) instanceof ContainmentCoreBlockEntity selected
				&& selected.supervisedBy(level, player.getUUID()) ? selected : null;
		if (coreTarget && level.getBlockEntity(position) instanceof ContainmentCoreBlockEntity core
				&& core.supervisedBy(level, player.getUUID())) {
			if (source != null && source != core && !player.isShiftKeyDown()) {
				if (!core.joinFacility(level, source)) {
					player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_DENIED), true);
					return InteractionResult.FAIL;
				}
				stack.remove(component);
				player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_FACILITY), true);
				return InteractionResult.SUCCESS;
			}
			stack.set(component, new FacilityLinkerData(GlobalPos.of(level.dimension(), position)));
			player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_SOURCE), true);
			return InteractionResult.SUCCESS;
		}

		if (source != null && state.getBlock() instanceof IContainmentDoorBlock) {
			if (source.linkDoor(level, position, state)) {
				if (state.getBlock() instanceof CustomDoorNodeBlock node && state.getValue(CustomDoorNodeBlock.NODE)) {
					node.bindAdjacentFrame(level, position, state);
				}
				stack.remove(component);
				player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_SUCCEEDED), true);
				return InteractionResult.SUCCESS;
			}
			player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_DOOR_DENIED), true);
			return InteractionResult.FAIL;
		}
		if (source != null && state.getBlock() instanceof FacilityStationBlock stationBlock
				&& position.distSqr(source.getBlockPos()) <= STATION_LINK_DISTANCE_SQUARED
				&& level.isLoaded(position)) {
			var blockEntity = level.getBlockEntity(position);
			boolean archive = stationBlock.kind() == FacilityStations.Kind.SPECIAL_ARCHIVE;
			if (archive && blockEntity == null) {
				blockEntity = stationBlock.newBlockEntity(position, state);
				level.setBlockEntity(blockEntity);
			}
			if (blockEntity instanceof FacilityStationBlockEntity station) {
				boolean linked = archive && station.claimLegacyArchive(player.getUUID(), source.facilityId());
				if (!linked && player.getUUID().equals(station.owner())) {
					station.bind(stationBlock.kind() == FacilityStations.Kind.TERMINAL ? source.unitId() : source.facilityId());
					linked = true;
				}
				if (linked) {
					stack.remove(component);
					return feedback(player, ContainmentTranslationKeys.LINK_STATION, true);
				}
			}
		}
		if (source != null && state.getBlock() instanceof ContainmentAlarmLampBlock
				&& position.distSqr(source.getBlockPos()) <= STATION_LINK_DISTANCE_SQUARED
				&& FacilitySavedData.get(level.getServer()).bindAlarm(source.unitId(), GlobalPos.of(level.dimension(), position))) {
			stack.remove(component);
			return feedback(player, ContainmentTranslationKeys.ALARM_LINKED, true);
		}

		player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_DENIED), true);
		return InteractionResult.FAIL;
	}

	private InteractionResult linkAirlock(ItemStack stack, ServerPlayer player, ServerLevel level, BlockPos position,
	                                     FacilityLinkerData selection) {
		var ledger = FacilitySavedData.get(level.getServer());
		var target = GlobalPos.of(level.dimension(), position);
		var unit = ledger.doorUnit(target).orElse(null);
		var facility = ledger.unitFacility(unit).flatMap(ledger::facility).orElse(null);
		if (facility == null || !facility.supervisor().equals(player.getUUID())) {
			return feedback(player, ContainmentTranslationKeys.AIRLOCK_DENIED, false);
		}
		var component = LcDataComponents.FACILITY_LINKER.get();
		if (selection == null || !selection.door()) {
			if (ledger.unpairAirlock(target)) {
				stack.remove(component);
				return feedback(player, ContainmentTranslationKeys.AIRLOCK_UNLINKED, true);
			}
			stack.set(component, new FacilityLinkerData(target, true));
			return feedback(player, ContainmentTranslationKeys.AIRLOCK_SELECTED, true);
		}
		var first = selection.core();
		if (!first.dimension().equals(level.dimension()) || first.pos().distSqr(position) > STATION_LINK_DISTANCE_SQUARED
				|| !level.isLoaded(first.pos())) {
			return feedback(player, ContainmentTranslationKeys.AIRLOCK_DENIED, false);
		}
		var firstState = level.getBlockState(first.pos());
		var secondState = level.getBlockState(position);
		if (!(firstState.getBlock() instanceof IContainmentDoorBlock firstDoor)
				|| !(secondState.getBlock() instanceof IContainmentDoorBlock secondDoor)
				|| firstDoor.isOpen(level, first.pos(), firstState) && secondDoor.isOpen(level, position, secondState)
				|| !ledger.pairAirlock(unit, first, target)) {
			return feedback(player, ContainmentTranslationKeys.AIRLOCK_DENIED, false);
		}
		stack.remove(component);
		return feedback(player, ContainmentTranslationKeys.AIRLOCK_LINKED, true);
	}

	private static InteractionResult feedback(ServerPlayer player, String key, boolean success) {
		player.sendSystemMessage(Component.translatable(key), true);
		return success ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}
}
