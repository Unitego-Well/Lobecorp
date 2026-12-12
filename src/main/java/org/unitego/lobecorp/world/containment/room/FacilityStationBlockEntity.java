package org.unitego.lobecorp.world.containment.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.unitego.lobecorp.registry.world.block.LcBlockEntities;
import org.unitego.lobecorp.registry.world.block.LcBlocks;

import java.util.UUID;

public class FacilityStationBlockEntity extends BlockEntity {
	private UUID binding;
	private UUID owner;

	public FacilityStationBlockEntity(BlockPos position, BlockState state) {
		super(LcBlockEntities.FACILITY_STATION.get(), position, state);
	}

	public UUID binding() {
		return binding;
	}

	public UUID owner() {
		return owner;
	}

	public void setOwner(UUID owner) {
		this.owner = owner;
		setChanged();
	}

	public void bind(UUID target) {
		binding = target;
		setChanged();
	}

	public boolean claimLegacyArchive(UUID supervisor, UUID facility) {
		if (!getBlockState().is(LcBlocks.SPECIAL_ARCHIVE_TERMINAL.get()) || owner != null || binding != null) {
			return false;
		}
		owner = supervisor;
		binding = facility;
		setChanged();
		return true;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		binding = input.read("binding", UUIDUtil.CODEC).orElse(null);
		owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (binding != null) {
			output.store("binding", UUIDUtil.CODEC, binding);
		}
		if (owner != null) {
			output.store("owner", UUIDUtil.CODEC, owner);
		}
	}
}
