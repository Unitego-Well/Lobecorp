package org.unitego.lobecorp.world.item.tool;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.unitego.lobecorp.world.containment.AbnormalityEggShellEntity;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.containment.data.SpecimenState;
import org.unitego.lobecorp.world.item.component.DormantEggData;

import java.util.Optional;

public class ContainmentEncapsulatorItem extends Item {
	public ContainmentEncapsulatorItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	public InteractionResult encapsulate(Player player, AbnormalityEggShellEntity shell) {
		if (!(shell.level() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}

		var ledger = FacilitySavedData.get(level.getServer());
		var specimen = ledger.specimen(shell.facilityId(), shell.specimenId()).orElse(null);
		long now = level.getServer().overworld().getGameTime();
		if (shell.isRemoved() || shell.expired(now) || specimen == null || !specimen.definition().equals(shell.definition())
				|| shell.claimVersion() != 0 && specimen.claimVersion() != shell.claimVersion()
				|| specimen.entity().filter(shell.getUUID()::equals).isEmpty()) {
			return InteractionResult.FAIL;
		}

		var slot = shell.wild() ? ledger.findWildSlot(shell.specimenId()).orElse(null) : null;
		if (shell.wild() && (slot == null || slot.shellExpireGameTime().isEmpty() || slot.expired(now))) {
			return InteractionResult.FAIL;
		}

		var dormant = specimen.withState(SpecimenState.DORMANT_EGG, specimen.unit(), Optional.empty(), specimen.lastPosition(),
				shell.wild() ? 0 : Math.max(1, now), specimen.migrationExpireGameTime(), 0, specimen.stability());
		if (!ledger.tryTransitionSpecimen(shell.facilityId(), shell.specimenId(), SpecimenState.WILD_EGG_SHELL,
				specimen.claimVersion(), dormant)) {
			return InteractionResult.FAIL;
		}

		var egg = new DormantEggData(specimen.definition(), shell.specimenId(), ledger.revision(), false,
				specimen.unit(), specimen.unitId());
		if (slot != null) {
			ledger.releaseWildSlot(slot.region(), slot.claimVersion());
		}
		shell.discard();
		DormantEggItem.give(player, egg);
		return InteractionResult.SUCCESS;
	}
}
