package org.unitego.lobecorp.world.containment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.containment.data.FacilitySavedData;
import org.unitego.lobecorp.world.entity.employee.FacilityEmployee;

import java.util.Optional;
import java.util.UUID;

import static net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG;

public final class PortraitBond {
	public static final Codec<PortraitBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("employee").forGetter(bond -> bond.employee),
			UUIDUtil.CODEC.fieldOf("facility").forGetter(bond -> bond.facility),
			NON_NEGATIVE_LONG.fieldOf("expires").forGetter(bond -> bond.expires)
	).apply(instance, PortraitBond::new));

	private final UUID employee;
	private final UUID facility;
	private final long expires;

	public PortraitBond(UUID employee, UUID facility, long expires) {
		this.employee = employee;
		this.facility = facility;
		this.expires = expires;
	}

	public static LivingEntity consume(LivingEntity worker, ServerLevel level, UUID workFacility) {
		var removed = worker.removeData(LcAttachmentTypes.PORTRAIT_BOND);
		var bond = removed == null ? null : removed.orElse(null);
		if (bond == null || !bond.facility.equals(workFacility) || bond.expires <= level.getServer().overworld().getGameTime()) {
			return worker;
		}
		var facility = FacilitySavedData.get(level.getServer()).facility(workFacility).orElse(null);
		if (facility != null && level.getEntity(bond.employee) instanceof FacilityEmployee employee && employee != worker
				&& employee.isAlive() && level.isLoaded(employee.blockPosition()) && employee.serves(workFacility, facility.supervisor())) {
			return employee;
		}
		return worker;
	}
}
