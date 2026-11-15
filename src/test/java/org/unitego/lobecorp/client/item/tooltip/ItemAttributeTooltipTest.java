package org.unitego.lobecorp.client.item.tooltip;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentMigrationTranslationKeys;
import org.unitego.lobecorp.world.item.component.EquipmentPending;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ItemAttributeTooltipTest {
	@Test
	public void unknownExtensionPreventsPartialMerge() {
		var value = Component.translatable("neoforge.modifier.plus", "+10", "health");
		var original = List.<Component>of(Component.translatable("item.modifiers.mainhand"), value,
				Component.literal("third-party extension"), Component.empty(),
				Component.translatable("item.modifiers.offhand"), value, Component.empty());
		var tooltip = new ArrayList<>(original);
		ItemAttributeTooltip.normalize(tooltip);
		assertEquals(original, tooltip);
	}

	@Test
	public void duplicateHeadersRemainUntouched() {
		var value = Component.translatable("neoforge.modifier.plus", "+10", "health");
		var original = List.<Component>of(Component.translatable("item.modifiers.mainhand"), value, Component.empty(),
				Component.translatable("item.modifiers.mainhand"), value, Component.empty(),
				Component.translatable("item.modifiers.offhand"), value, Component.empty());
		var tooltip = new ArrayList<>(original);
		ItemAttributeTooltip.normalize(tooltip);
		assertEquals(original, tooltip);
	}

	@Test
	public void equalBackSectionsMergeWithoutRemovingFooter() {
		var name = Component.literal("失乐园");
		var footer = Component.literal("lobecorp:paradise_lost_curios");
		var value = Component.translatable("neoforge.modifier.plus", "+10", Component.translatable("attribute.name.generic.max_health"));
		var tooltip = new ArrayList<Component>(List.of(name, Component.empty(),
				Component.translatable("curios.modifiers.ego_curios_left_back"), value, Component.empty(),
				Component.translatable("curios.modifiers.ego_curios_right_back"), value.copy(), Component.empty(), footer));
		var section = List.of(Component.empty(), Component.translatable(EgoEquipmentTranslationKeys.BACK), value);
		ItemAttributeTooltip.normalize(tooltip);
		assertEquals(List.of(name, section.getFirst(), section.get(1), value, Component.empty(), footer), tooltip);
	}

	@Test
	public void handsMergeOnlyWhenAttributeAndValueMatch() {
		var main = Component.translatable("item.modifiers.mainhand");
		var off = Component.translatable("item.modifiers.offhand");
		var mainSpeed = Component.translatable("neoforge.modifier.take", "-3.5", "主手攻击速度");
		var offSpeed = Component.translatable("neoforge.modifier.take", "-3.5", "副手攻击速度");
		var original = List.<Component>of(Component.empty(), main, mainSpeed, Component.empty(), off, offSpeed);
		var tooltip = new ArrayList<>(original);
		assertEquals(original, ItemAttributeTooltip.normalize(tooltip));
		assertEquals(original, tooltip);
		tooltip.set(5, mainSpeed.copy());
		ItemAttributeTooltip.normalize(tooltip);
		assertEquals(List.of(Component.empty(), Component.translatable(EgoEquipmentTranslationKeys.MAIN_OFF_HAND), mainSpeed), tooltip);
	}

	@Test
	public void solemnConfirmationDoesNotProduceALine() {
		var lines = new ArrayList<Component>();
		new EquipmentPending(List.of(EquipmentMigrationTranslationKeys.HITSCAN_TARGET_ORDER)).addToTooltip(lines::add);
		assertEquals(List.of(), lines);
	}
}
