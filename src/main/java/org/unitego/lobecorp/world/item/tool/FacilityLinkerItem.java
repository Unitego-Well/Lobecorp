package org.unitego.lobecorp.world.item.tool;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.unitego.lobecorp.registry.translation.ContainmentTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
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
		if (!coreTarget && !(state.getBlock() instanceof AirtightDoorBlock || state.getBlock() instanceof FacilityStationBlock)) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		var component = LcDataComponents.FACILITY_LINKER.get();
		var data = stack.get(component);
		var source = data != null && data.core().dimension().equals(level.dimension()) && level.isLoaded(data.core().pos())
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

		if (source != null && state.getBlock() instanceof AirtightDoorBlock) {
			if (source.linkDoor(level, position, state)) {
				stack.remove(component);
				player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_SUCCEEDED), true);
				return InteractionResult.SUCCESS;
			}
			player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_DOOR_DENIED), true);
			return InteractionResult.FAIL;
		}
		if (source != null && state.getBlock() instanceof FacilityStationBlock stationBlock
				&& position.distSqr(source.getBlockPos()) <= STATION_LINK_DISTANCE_SQUARED
				&& level.getBlockEntity(position) instanceof FacilityStationBlockEntity station
				&& player.getUUID().equals(station.owner())) {
			station.bind(stationBlock.kind() == FacilityStations.Kind.TERMINAL ? source.unitId() : source.facilityId());
			stack.remove(component);
			player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_STATION), true);
			return InteractionResult.SUCCESS;
		}

		player.sendSystemMessage(Component.translatable(ContainmentTranslationKeys.LINK_DENIED), true);
		return InteractionResult.FAIL;
	}
}
