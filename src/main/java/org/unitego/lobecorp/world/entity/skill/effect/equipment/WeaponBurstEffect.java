package org.unitego.lobecorp.world.entity.skill.effect.equipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.virtualentity.SkillVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.List;

public class WeaponBurstEffect extends SkillVirtualEntity {
	private final LivingEntity owner;
	private final LivingEntity target;
	private final IEgoWeapon weapon;
	private final float[] damages;
	private final List<LcDamageType> channels;

	public WeaponBurstEffect(VirtualEntityType<?> type,
	                         Level level) {
		super(type, level);
		owner = null;
		target = null;
		weapon = null;
		damages = new float[0];
		channels = List.of();
	}

	public WeaponBurstEffect(ServerLevel level, LivingEntity owner, LivingEntity target, IEgoWeapon weapon, float[] damages, List<LcDamageType> channels) {
		super(VirtualEntityTypes.WEAPON_BURST.get(),
				level, owner.position(), damages.length + 1, owner, true, null, false);
		this.owner = owner;
		this.target = target;
		this.weapon = weapon;
		this.damages = damages.clone();
		this.channels = List.copyOf(channels);
	}

	@Override
	protected void tickEffect() {
		if (!target.isAlive() || target.level() != level() || owner.getMainHandItem().getItem() != weapon) {
			remove();
			return;
		}
		int index = (int) (level().getGameTime() - createdGameTime());
		if (index > 0 && index < damages.length) {
			EgoEquipmentUtil.strike(owner, target, weapon, damages[index], true, channels);
		}
	}
}
