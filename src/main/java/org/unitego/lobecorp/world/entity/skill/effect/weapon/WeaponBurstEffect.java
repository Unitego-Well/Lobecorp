package org.unitego.lobecorp.world.entity.skill.effect.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.virtualentity.SkillVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.List;

public class WeaponBurstEffect extends SkillVirtualEntity {
	private final LivingEntity owner;
	private final LivingEntity target;
	private final IEgoWeapon weapon;
	private final ItemStack sourceStack;
	private final InteractionHand hand;
	private final boolean alreadyDifficultyScaled;
	private final List<Float> damages;
	private final List<LcDamageType> channels;

	public WeaponBurstEffect(VirtualEntityType<?> type,
	                         Level level) {
		super(type, level);
		owner = null;
		target = null;
		weapon = null;
		sourceStack = ItemStack.EMPTY;
		hand = InteractionHand.MAIN_HAND;
		alreadyDifficultyScaled = false;
		damages = List.of();
		channels = List.of();
	}

	public WeaponBurstEffect(ServerLevel level, LivingEntity owner, LivingEntity target, IEgoWeapon weapon,
	                         WeaponAttackPlan plan, ItemStack sourceStack, InteractionHand hand) {
		this(level, owner, target, weapon, plan, sourceStack, hand, false);
	}

	public WeaponBurstEffect(ServerLevel level, LivingEntity owner, LivingEntity target, IEgoWeapon weapon,
	                         WeaponAttackPlan plan, ItemStack sourceStack, InteractionHand hand, boolean alreadyDifficultyScaled) {
		super(VirtualEntityTypes.WEAPON_BURST.get(),
				level, owner.position(), plan.damage().size() + 1, owner, true, null, false);
		this.owner = owner;
		this.target = target;
		this.weapon = weapon;
		this.sourceStack = sourceStack.copy();
		this.hand = hand;
		this.alreadyDifficultyScaled = alreadyDifficultyScaled;
		this.damages = plan.damage();
		this.channels = plan.channels();
	}

	@Override
	protected void tickEffect() {
		if (!target.isAlive() || target.level() != level() || owner.getItemInHand(hand).getItem() != weapon) {
			remove();
			return;
		}
		int index = (int) (level().getGameTime() - createdGameTime());
		if (index > 0 && index < damages.size()) {
			EgoWeaponUtil.strike(owner, target, weapon, damages.get(index), true, channels, sourceStack, alreadyDifficultyScaled);
		}
	}
}
