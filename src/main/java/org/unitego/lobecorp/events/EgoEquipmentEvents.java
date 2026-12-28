package org.unitego.lobecorp.events;

import org.unitego.lobecorp.api.item.ItemHands;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.registry.world.effect.EgoEquipmentEffects;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import net.minecraft.world.InteractionHand;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.egoequipment.WeaponCatalog;
import org.unitego.egoequipment.WeaponSkillEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemOperations;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentSynergyUtil;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class EgoEquipmentEvents {
	@SubscribeEvent
	public static void expireHunting(EntityTickEvent.Post event) {
		if (!(event.getEntity() instanceof LivingEntity owner) || owner.level().isClientSide()
				|| !owner.hasEffect(EgoEquipmentEffects.RED_EYES_HUNTING)) {
			return;
		}
		if (!WeaponCatalog.hunting(owner.getMainHandItem())
				&& !(ItemHands.canUse(owner, InteractionHand.OFF_HAND) && WeaponCatalog.hunting(owner.getOffhandItem()))) {
			owner.removeEffect(EgoEquipmentEffects.RED_EYES_HUNTING);
		}
	}

	@SubscribeEvent
	public static void checkCast(WeaponSkillEvent.Cast event) {
		var use = event.use();
		var source = use.source();
		if (WeaponCatalog.find(source).isEmpty() || !(IEgoWeapon.provider(source.getItem()) instanceof IEgoWeapon weapon)) {
			return;
		}
		var owner = use.player();
		var hand = owner.getOffhandItem() == source ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		if (!weapon.canUse(owner, source)
				|| WeaponSkillUtil.activeEntry(owner, weapon, hand, ItemSkills.PRIMARY) != null
				|| WeaponSkillUtil.activeEntry(owner, weapon, hand, ItemSkills.SECONDARY) != null) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onWeaponSkill(WeaponSkillEvent event) {
		var use = event.use();
		if (event.phase() == WeaponSkillEvent.Phase.ACTIVATED
				&& IEgoWeapon.provider(use.source().getItem()) instanceof IEgoWeapon weapon) {
			EgoWeaponUtil.beginCombat(use.player(), weapon);
		}
	}

	@SubscribeEvent
	public static void changed(LivingEquipmentChangeEvent event) {
		if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
			ItemOperations.refreshSources(player);
		}
		if (event.getEntity().hasData(LcAttachmentTypes.EGO_SYNERGY) || IEgoWeapon.provider(event.getFrom().getItem()) instanceof IEgoWeapon
				|| IEgoWeapon.provider(event.getTo().getItem()) instanceof IEgoWeapon) {
			EgoEquipmentSynergyUtil.markDirty(event.getEntity());
		}
	}
}
