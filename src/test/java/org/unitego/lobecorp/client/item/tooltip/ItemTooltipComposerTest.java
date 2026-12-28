package org.unitego.lobecorp.client.item.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ItemTooltipComposerTest {
	@Test
	public void normalPreservesOriginalContentAndKeepsAdvancedTail() {
		var name = Component.literal("Syrinx");
		var danger = Component.literal("zayin");
		var lore = Component.literal("description");
		var attribute = Component.literal("attribute");
		var hint = Component.literal("Hold Shift for details");
		var requirement = Component.literal("requirement");
		var id = Component.literal("ego_curios:syrinx_curios");
		var count = Component.literal("12 components");
		var afterIdBlock = Component.literal("third-party footer");
		var tooltip = new ArrayList<Component>(List.of(name, lore, attribute, id, count, afterIdBlock));

		ItemTooltipComposer.normal(tooltip, danger, hint, List.of(requirement),
				List.of(id, count));

		assertEquals(List.of(name, danger, hint.copy().withStyle(ChatFormatting.GRAY), lore, attribute,
				requirement, id, count, afterIdBlock), tooltip);
	}

	@Test
	public void detailedWritesNameLevelDescriptionInOrder() {
		var name = Component.literal("Syrinx");
		var danger = Component.literal("zayin");
		var first = Component.literal("first description line");
		var second = Component.literal("second description line");
		var requirement = Component.literal("requirement");
		var id = Component.literal("ego_curios:syrinx_curios");
		var count = Component.literal("12 components");
		var tooltip = new ArrayList<Component>(List.of(name, id, count));

		ItemTooltipComposer.detailed(tooltip, name, danger, List.of(first, second), List.of(requirement));

		assertEquals(List.of(name, danger, first, second, requirement), tooltip);
	}

	@Test
	public void missingDangerAndDescriptionStillProducesStableOrder() {
		var name = Component.literal("Warp anchor");
		var tooltip = new ArrayList<Component>(List.of(name, Component.literal("old detail")));

		ItemTooltipComposer.detailed(tooltip, name, null, List.of(), List.of());

		assertEquals(List.of(name), tooltip);
	}
}
