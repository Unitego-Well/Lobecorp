package org.unitego.lobecorp.client.containment;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.api.virtue.VirtueType;
import org.unitego.lobecorp.api.virtue.Virtues;
import org.unitego.lobecorp.registry.translation.ContainmentUiTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentRequirementTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.damage.LcDamageUtil;
import org.unitego.lobecorp.util.entity.damage.ResourceBreakUtil;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import org.unitego.lobecorp.world.item.component.VirtueRequirements;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;

public class SupervisorProfilePanel {
	public static ContainmentPanel create(LocalPlayer player) {
		var panel = ContainmentPanel.create(Component.translatable(ContainmentUiTranslationKeys.PROFILE));
		var suit = EgoArmorSuitUtil.equipped(player).orElse(null);
		var panic = ResourceBreakUtil.state(player).panicBroken() ? ContainmentUiTranslationKeys.PANIC_ACTIVE
				: ContainmentUiTranslationKeys.PANIC_CLEAR;
		panel.replaceContent(content -> {
			content.addChild(ContainmentPanel.label(Component.translatable(ContainmentUiTranslationKeys.PROFILE_BINDINGS,
					ContainmentKeys.profileKeyText(), ContainmentKeys.workKeyText())));
			if (suit != null && suit.stack().getItem() instanceof EgoArmorSuitItem item) {
				var stack = suit.stack();
				var status = item.isActive(player, stack) ? ContainmentUiTranslationKeys.SUIT_ACTIVE
						: ContainmentUiTranslationKeys.SUIT_SUPPRESSED;
				content.addChild(ContainmentPanel.label(Component.translatable(ContainmentUiTranslationKeys.EGO,
						stack.getHoverName(), Component.translatable(status))));
				stack.getOrDefault(LcDataComponents.VIRTUE_REQUIREMENTS.get(), VirtueRequirements.NONE)
						.addToTooltip(text -> content.addChild(ContainmentPanel.label(text)), player, false);
			} else {
				content.addChild(ContainmentPanel.label(Component.translatable(ContainmentUiTranslationKeys.EGO_EMPTY)));
			}
			for (var virtue : VirtueType.values()) {
				content.addChild(ContainmentPanel.label(Component.translatable(ContainmentUiTranslationKeys.VIRTUE_PROGRESS,
						Component.translatable(name(virtue)), Virtues.rating(player, virtue).name(),
						points(Virtues.points(player, virtue)), points(Virtues.basePoints(player, virtue)))));
			}
			content.addChild(ContainmentPanel.label(Component.translatable(ContainmentUiTranslationKeys.PANIC,
					Component.translatable(panic), points(LcDamageUtil.getRationality(player)),
					points(LcDamageUtil.getMaxRationality(player)))));
		});
		return panel;
	}

	private static double points(double value) {
		return Math.round(value * 10) / 10.0;
	}

	private static String name(VirtueType virtue) {
		return switch (virtue) {
			case FORTITUDE -> EquipmentRequirementTranslationKeys.FORTITUDE;
			case PRUDENCE -> EquipmentRequirementTranslationKeys.PRUDENCE;
			case TEMPERANCE -> EquipmentRequirementTranslationKeys.TEMPERANCE;
			case JUSTICE -> EquipmentRequirementTranslationKeys.JUSTICE;
		};
	}
}
