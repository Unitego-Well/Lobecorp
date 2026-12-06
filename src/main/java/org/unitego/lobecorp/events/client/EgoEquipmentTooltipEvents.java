package org.unitego.lobecorp.events.client;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.client.item.tooltip.ItemTooltipComposer;
import org.unitego.lobecorp.client.item.tooltip.ItemTooltipKeyMappings;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.operation.ItemOperation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE, value = Dist.CLIENT)
public class EgoEquipmentTooltipEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onTooltip(ItemTooltipEvent event) {
		var stack = event.getItemStack();
		var tooltip = event.getToolTip();
		if (tooltip.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()
				.equals(Lobecorp.NAMESPACE)) {
			return;
		}
		var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
		if (!event.getFlags().isCreative() && display.hideTooltip()) {
			return;
		}

		var danger = DangerLevelUtil.get(stack)
				.map(level -> Component.literal(level.name()).withColor(level.rgb()))
				.orElse(null);
		var item = stack.getItem();
		var supportsDetails = item instanceof EgoCurioItem || item instanceof IEgoWeapon
				|| item instanceof EgoArmorItem || item instanceof EgoArmorSuitItem;
		if (supportsDetails && ItemTooltipKeyMappings.detailed()) {
			var details = item instanceof EgoArmorSuitItem suit ? armorSuitLines(stack, suit, event.getEntity()) : skillLines(stack);
			ItemTooltipComposer.detailed(tooltip, tooltip.getFirst(), danger, details,
					requirementsLines(stack, event.getEntity(), false));
		} else {
			var hint = supportsDetails ? ItemTooltipKeyMappings.hint() : Component.empty();
			var status = new ArrayList<Component>();
			var pending = stack.get(LcDataComponents.EQUIPMENT_PENDING);
			if (pending != null) {
				pending.addToTooltip(status::add);
			}
			status.addAll(requirementsLines(stack, event.getEntity(), true));
			ItemTooltipComposer.normal(tooltip, danger, hint, status, advancedLines(stack, event.getFlags(), tooltip));
		}
	}

	private static List<Component> armorSuitLines(ItemStack stack, EgoArmorSuitItem suit, @Nullable Player wearer) {
		var lines = new ArrayList<Component>();
		var totals = new LinkedHashMap<Holder<Attribute>, AttributeModifier>();
		for (var entry : suit.resolveNativeModifiers(stack, wearer).modifiers()) {
			if (!entry.slotType().matches(EgoCurioSlots.SUIT_IDENTIFIER)) {
				continue;
			}
			var attribute = entry.attributeHolder();
			var modifier = entry.modifier();
			if (modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
				totals.merge(attribute, modifier, (first, second) ->
						new AttributeModifier(first.id(), first.amount() + second.amount(), first.operation()));
			} else {
				lines.add(attribute.value().toComponent(modifier, TooltipFlag.NORMAL));
			}
		}
		totals.forEach((attribute, modifier) -> lines.add(attribute.value().toComponent(modifier, TooltipFlag.NORMAL)));
		var format = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT;
		for (var type : LcDamageType.values()) {
			lines.add(Component.translatable(type.getVulnerable().value().getDescriptionId())
					.append(" ×").append(format.format(suit.spec().multiplier(type))).withStyle(ChatFormatting.GRAY));
		}
		return lines;
	}

	/// 只保留 F3+H 的原版物品 ID 与组件数量，位置保持在重建后的末尾。
	private static List<Component> advancedLines(ItemStack stack, TooltipFlag flag, List<Component> tooltip) {
		if (!flag.isAdvanced()) {
			return List.of();
		}
		var id = Component.literal(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
				.withStyle(ChatFormatting.DARK_GRAY);
		var count = stack.getComponents().size();
		var countLine = count > 0
				? Component.translatable("item.components", count).withStyle(ChatFormatting.DARK_GRAY)
				: null;
		for (var index = tooltip.size() - 1; index > 0; index--) {
			if (!tooltip.get(index).equals(id)) {
				continue;
			}
			if (index + 1 < tooltip.size() && tooltip.get(index + 1).equals(countLine)) {
				return List.of(tooltip.get(index), tooltip.get(index + 1));
			}
			return List.of(tooltip.get(index));
		}
		return List.of();
	}

	private static List<Component> skillLines(ItemStack stack) {
		var lines = new ArrayList<Component>();
		var skills = stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
		var language = Language.getInstance();
		skills.entries().forEach(entry -> {
			var key = entry.logic().toLanguageKey("entity_skill");
			var name = switch (entry.id().getPath()) {
				case "primary" -> WeaponHintTranslationKeys.PRIMARY;
				case "secondary" -> WeaponHintTranslationKeys.SECONDARY;
				case "aim" -> WeaponHintTranslationKeys.AIM;
				default -> WeaponHintTranslationKeys.UNKNOWN;
			};
			lines.add(language.has(key) ? Component.translatable(key)
					: Component.translatable(name, entry.id().getPath()));
			var description = entry.definition().map(IEntitySkill::descriptionKey).orElse(null);
			if (description != null && language.has(description)) {
				lines.add(Component.translatable(description).withStyle(ChatFormatting.GRAY));
			} else {
				entry.triggers().stream().map(trigger -> {
					var operation = trigger.operation() == ItemOperation.ATTACK
							? WeaponHintTranslationKeys.ATTACK : WeaponHintTranslationKeys.USE;
					var gesture = switch (trigger.gesture()) {
						case LONG_PRESS -> WeaponHintTranslationKeys.LONG;
						case RELEASE -> WeaponHintTranslationKeys.RELEASE;
						default -> WeaponHintTranslationKeys.SHORT;
					};
					return Component.translatable(gesture, Component.translatable(operation)).withStyle(ChatFormatting.GRAY);
				}).distinct().forEach(lines::add);
			}
		});
		return lines;
	}

	private static List<Component> requirementsLines(ItemStack stack, @Nullable Player player, boolean missingOnly) {
		var requirements = stack.get(LcDataComponents.VIRTUE_REQUIREMENTS.get());
		if (requirements == null) {
			return List.of();
		}
		var lines = new ArrayList<Component>();
		requirements.addToTooltip(lines::add, player, missingOnly);
		return lines;
	}
}
